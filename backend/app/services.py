from datetime import datetime, timedelta, timezone
from decimal import Decimal, ROUND_HALF_UP
import httpx
from fastapi import HTTPException

NBU_API_URL = "https://bank.gov.ua/NBUStatService/v1/statdirectory/exchange?json"
CACHE_TTL_HOURS = 12


async def refresh_nbu_rates_if_needed(conn, currency_code: str) -> float:
    """Повертає актуальний курс валюти до UAH із кешу PostgreSQL або оновлює його з API НБУ."""
    code = currency_code.upper()
    if code == "UAH":
        return 1.0

    with conn.cursor() as cur:
        cur.execute(
            "SELECT rate_to_uah, updated_at FROM currency_rates WHERE currency_code = %s",
            (code,),
        )
        row = cur.fetchone()

    now = datetime.now(timezone.utc)
    if row and row["updated_at"]:
        updated_at = row["updated_at"]
        if updated_at.tzinfo is None:
            updated_at = updated_at.replace(tzinfo=timezone.utc)
        if now - updated_at < timedelta(hours=CACHE_TTL_HOURS):
            return float(row["rate_to_uah"])

    # Запит актуальних курсів до API НБУ
    try:
        async with httpx.AsyncClient(timeout=10.0) as client:
            response = await client.get(NBU_API_URL)
            response.raise_for_status()
            rates_data = response.json()
    except Exception as exc:
        if row:
            return float(row["rate_to_uah"])  # Резервне використання останнього збереженого курсу
        raise HTTPException(
            status_code=503,
            detail=f"Не вдалося отримати курси валют НБУ: {exc}",
        )

    target_rate = None
    with conn.cursor() as cur:
        for item in rates_data:
            cc = str(item.get("cc", "")).upper()
            rate = item.get("rate")
            if len(cc) == 3 and rate is not None:
                cur.execute(
                    """
                    INSERT INTO currency_rates (currency_code, rate_to_uah, updated_at)
                    VALUES (%s, %s, NOW())
                    ON CONFLICT (currency_code)
                    DO UPDATE SET rate_to_uah = EXCLUDED.rate_to_uah, updated_at = NOW()
                    """,
                    (cc, rate),
                )
                if cc == code:
                    target_rate = float(rate)
    conn.commit()

    if target_rate is None:
        raise HTTPException(status_code=400, detail=f"Валюту '{code}' не знайдено в довіднику НБУ")

    return target_rate


async def convert_amount(conn, amount: float, from_currency: str, to_currency: str) -> tuple[float, float]:
    """
    Конвертує суму з from_currency у to_currency.
    Повертає кортеж (applied_rate, converted_amount).
    """
    from_code = from_currency.upper()
    to_code = to_currency.upper()

    if from_code == to_code:
        rounded = float(Decimal(str(amount)).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP))
        return 1.0, rounded

    from_rate = await refresh_nbu_rates_if_needed(conn, from_code)
    to_rate = await refresh_nbu_rates_if_needed(conn, to_code)

    cross_rate = Decimal(str(from_rate)) / Decimal(str(to_rate))
    converted = (Decimal(str(amount)) * cross_rate).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)
    applied_rate = cross_rate.quantize(Decimal("0.0001"), rounding=ROUND_HALF_UP)

    return float(applied_rate), float(converted)