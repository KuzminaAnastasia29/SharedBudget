from typing import List
from fastapi import APIRouter, Depends, HTTPException, status
from app.database import get_db
from app.schemas import (
    CategoryResponse,
    ContributeGoalRequest,
    CreateGoalRequest,
    CreateTransactionRequest,
    GoalResponse,
    GroupBalanceResponse,
    GroupDetailsResponse,
    GroupMemberResponse,
    TransactionResponse,
)
from app.services import convert_amount

router = APIRouter(prefix="/api", tags=["SharedBudget API"])


@router.get("/health")
def health_check(conn=Depends(get_db)):
    """Перевірка доступності сервера та з'єднання з PostgreSQL."""
    with conn.cursor() as cur:
        cur.execute("SELECT 1 AS ok")
        result = cur.fetchone()
    return {"status": "ok", "database": bool(result and result["ok"] == 1)}


@router.get("/groups/{group_id}/balance", response_model=GroupBalanceResponse)
def get_group_balance(group_id: int, conn=Depends(get_db)):
    """Отримання агрегованого балансу групи через представлення v_group_balances."""
    with conn.cursor() as cur:
        cur.execute(
            """
            SELECT group_id, title, base_currency, monthly_limit,
                   total_income, total_expense, current_balance
            FROM v_group_balances
            WHERE group_id = %s
            """,
            (group_id,),
        )
        row = cur.fetchone()

    if not row:
        raise HTTPException(status_code=404, detail="Бюджетну групу не знайдено")

    return GroupBalanceResponse(
        group_id=row["group_id"],
        title=row["title"],
        base_currency=row["base_currency"],
        monthly_limit=float(row["monthly_limit"]) if row["monthly_limit"] is not None else None,
        total_income=float(row["total_income"]),
        total_expense=float(row["total_expense"]),
        current_balance=float(row["current_balance"]),
    )


@router.get("/groups/{group_id}/transactions", response_model=List[TransactionResponse])
def get_group_transactions(group_id: int, conn=Depends(get_db)):
    """Отримання стрічки транзакцій обраної групи."""
    with conn.cursor() as cur:
        cur.execute(
            """
            SELECT
                t.id,
                t.group_id,
                t.user_id,
                COALESCE(u.username, 'Учасник') AS author_name,
                t.category_id,
                t.type,
                t.amount,
                t.currency,
                t.exchange_rate,
                t.converted_amount,
                t.note,
                (EXTRACT(EPOCH FROM t.transaction_date) * 1000)::BIGINT AS transaction_date
            FROM transactions t
            LEFT JOIN users u ON t.user_id = u.id
            WHERE t.group_id = %s
            ORDER BY t.transaction_date DESC
            """,
            (group_id,),
        )
        rows = cur.fetchall()

    return [
        TransactionResponse(
            id=r["id"],
            group_id=r["group_id"],
            user_id=r["user_id"],
            author_name=r["author_name"],
            category_id=r["category_id"],
            type=r["type"],
            amount=float(r["amount"]),
            currency=r["currency"],
            exchange_rate=float(r["exchange_rate"]),
            converted_amount=float(r["converted_amount"]),
            note=r["note"],
            transaction_date=int(r["transaction_date"]),
        )
        for r in rows
    ]


@router.post(
    "/groups/{group_id}/transactions",
    response_model=TransactionResponse,
    status_code=status.HTTP_201_CREATED,
)
async def create_transaction(
        group_id: int,
        payload: CreateTransactionRequest,
        conn=Depends(get_db),
):
    """Створення нової транзакції з автоматичною конвертацією валюти в базову валюту групи."""
    with conn.cursor() as cur:
        cur.execute(
            "SELECT base_currency FROM budget_groups WHERE id = %s",
            (group_id,),
        )
        group = cur.fetchone()

    if not group:
        raise HTTPException(status_code=404, detail="Бюджетну групу не знайдено")

    base_currency = group["base_currency"]
    applied_rate, converted_amount = await convert_amount(
        conn=conn,
        amount=payload.amount,
        from_currency=payload.currency,
        to_currency=base_currency,
    )

    try:
        with conn.cursor() as cur:
            cur.execute(
                """
                INSERT INTO transactions (
                    group_id, user_id, category_id, type,
                    amount, currency, exchange_rate, converted_amount, note
                )
                VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s)
                RETURNING
                    id, group_id, user_id, category_id, type,
                    amount, currency, exchange_rate, converted_amount, note,
                    (EXTRACT(EPOCH FROM transaction_date) * 1000)::BIGINT AS transaction_date
                """,
                (
                    group_id,
                    1,  # Ідентифікатор активного користувача
                    payload.category_id,
                    payload.type,
                    payload.amount,
                    payload.currency.upper(),
                    applied_rate,
                    converted_amount,
                    payload.note,
                ),
            )
            created = cur.fetchone()
        conn.commit()
    except Exception as exc:
        conn.rollback()
        raise HTTPException(status_code=400, detail=f"Помилка збереження транзакції: {exc}")

    return TransactionResponse(
        id=created["id"],
        group_id=created["group_id"],
        user_id=created["user_id"],
        author_name="Учасник",
        category_id=created["category_id"],
        type=created["type"],
        amount=float(created["amount"]),
        currency=created["currency"],
        exchange_rate=float(created["exchange_rate"]),
        converted_amount=float(created["converted_amount"]),
        note=created["note"],
        transaction_date=int(created["transaction_date"]),
    )


@router.delete("/transactions/{transaction_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_transaction(transaction_id: int, conn=Depends(get_db)):
    """Видалення транзакції за її ідентифікатором."""
    with conn.cursor() as cur:
        cur.execute("DELETE FROM transactions WHERE id = %s RETURNING id", (transaction_id,))
        deleted = cur.fetchone()
    conn.commit()

    if not deleted:
        raise HTTPException(status_code=404, detail="Транзакцію не знайдено")
    return None


@router.get("/rates")
def get_cached_rates(conn=Depends(get_db)):
    """Повертає збережені курси валют із серверної таблиці currency_rates."""
    with conn.cursor() as cur:
        cur.execute(
            "SELECT currency_code, rate_to_uah, updated_at FROM currency_rates ORDER BY currency_code"
        )
        rows = cur.fetchall()
    return [
        {
            "currency_code": r["currency_code"],
            "rate_to_uah": float(r["rate_to_uah"]),
            "updated_at": r["updated_at"].isoformat() if r["updated_at"] else None,
        }
        for r in rows
    ]


@router.get("/categories", response_model=List[CategoryResponse])
def get_categories(conn=Depends(get_db)):
    """Отримання списку системних категорій доходів та витрат."""
    with conn.cursor() as cur:
        cur.execute(
            "SELECT id, name, type, icon_name, color_hex FROM categories ORDER BY id"
        )
        rows = cur.fetchall()
    return [
        CategoryResponse(
            id=r["id"],
            name=r["name"],
            type=r["type"],
            icon_name=r["icon_name"],
            color_hex=r["color_hex"] or "#4CAF50",
        )
        for r in rows
    ]


@router.get("/groups/{group_id}/goals", response_model=List[GoalResponse])
def get_savings_goals(group_id: int, conn=Depends(get_db)):
    """Отримання списку спільних цілей накопичення."""
    with conn.cursor() as cur:
        cur.execute(
            """
            SELECT id, group_id, title, target_amount, current_amount, deadline
            FROM savings_goals
            WHERE group_id = %s
            ORDER BY id DESC
            """,
            (group_id,),
        )
        rows = cur.fetchall()
    return [
        GoalResponse(
            id=r["id"],
            group_id=r["group_id"],
            title=r["title"],
            target_amount=float(r["target_amount"]),
            current_amount=float(r["current_amount"]),
            deadline=r["deadline"].isoformat() if r["deadline"] else None,
        )
        for r in rows
    ]


@router.post(
    "/groups/{group_id}/goals",
    response_model=GoalResponse,
    status_code=status.HTTP_201_CREATED,
)
def create_savings_goal(
        group_id: int, payload: CreateGoalRequest, conn=Depends(get_db)
):
    """Створення нової спільної цілі накопичення."""
    with conn.cursor() as cur:
        cur.execute(
            """
            INSERT INTO savings_goals (group_id, title, target_amount, deadline)
            VALUES (%s, %s, %s, %s)
            RETURNING id, group_id, title, target_amount, current_amount, deadline
            """,
            (group_id, payload.title, payload.target_amount, payload.deadline),
        )
        r = cur.fetchone()
    conn.commit()
    return GoalResponse(
        id=r["id"],
        group_id=r["group_id"],
        title=r["title"],
        target_amount=float(r["target_amount"]),
        current_amount=float(r["current_amount"]),
        deadline=r["deadline"].isoformat() if r["deadline"] else None,
    )


@router.post("/goals/{goal_id}/contribute", response_model=GoalResponse)
def contribute_to_goal(
        goal_id: int, payload: ContributeGoalRequest, conn=Depends(get_db)
):
    """Поповнення спільної цілі накопичення."""
    with conn.cursor() as cur:
        cur.execute(
            """
            UPDATE savings_goals
            SET current_amount = current_amount + %s
            WHERE id = %s
            RETURNING id, group_id, title, target_amount, current_amount, deadline
            """,
            (payload.amount, goal_id),
        )
        r = cur.fetchone()
    conn.commit()

    if not r:
        raise HTTPException(status_code=404, detail="Ціль не знайдено")

    return GoalResponse(
        id=r["id"],
        group_id=r["group_id"],
        title=r["title"],
        target_amount=float(r["target_amount"]),
        current_amount=float(r["current_amount"]),
        deadline=r["deadline"].isoformat() if r["deadline"] else None,
    )


@router.get("/groups/{group_id}/details", response_model=GroupDetailsResponse)
def get_group_details(group_id: int, conn=Depends(get_db)):
    """Детальна інформація про групу, код запрошення та список учасників."""
    with conn.cursor() as cur:
        cur.execute(
            """
            SELECT id, title, description, base_currency, monthly_limit, invite_code
            FROM budget_groups
            WHERE id = %s
            """,
            (group_id,),
        )
        group = cur.fetchone()

        if not group:
            raise HTTPException(status_code=404, detail="Групу не знайдено")

        cur.execute(
            """
            SELECT u.id AS user_id, u.username, u.email, gm.role
            FROM group_members gm
            JOIN users u ON gm.user_id = u.id
            WHERE gm.group_id = %s
            ORDER BY gm.joined_at ASC
            """,
            (group_id,),
        )
        members = cur.fetchall()

    return GroupDetailsResponse(
        id=group["id"],
        title=group["title"],
        description=group["description"],
        base_currency=group["base_currency"],
        monthly_limit=float(group["monthly_limit"]) if group["monthly_limit"] is not None else None,
        invite_code=group["invite_code"],
        members=[
            GroupMemberResponse(
                user_id=m["user_id"],
                username=m["username"],
                email=m["email"],
                role=m["role"],
            )
            for m in members
        ],
    )