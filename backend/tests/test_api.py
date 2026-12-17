import pytest
from pydantic import ValidationError
from fastapi.testclient import TestClient
from app.main import app
from app.schemas import CreateTransactionRequest

client = TestClient(app)


def test_docs_endpoint_available():
    """Перевірка доступності автоматичної документації Swagger UI."""
    response = client.get("/docs")
    assert response.status_code == 200


def test_openapi_schema_contains_budget_routes():
    """Перевірка реєстрації основних REST-ендпоінтів у схемі OpenAPI."""
    response = client.get("/openapi.json")
    assert response.status_code == 200
    paths = response.json()["paths"]
    assert "/api/health" in paths
    assert "/api/groups/{group_id}/balance" in paths
    assert "/api/groups/{group_id}/transactions" in paths
    assert "/api/transactions/{transaction_id}" in paths
    assert "/api/rates" in paths


def test_create_transaction_schema_valid():
    """Перевірка коректної валідації валідної витрати."""
    tx = CreateTransactionRequest(
        group_id=1,
        category_id=2,
        type="expense",
        amount=250.50,
        currency="EUR",
        note="Продукти"
    )
    assert tx.amount == 250.50
    assert tx.currency == "EUR"


def test_create_transaction_schema_rejects_negative_amount():
    """Перевірка відхилення транзакції з від'ємною або нульовою сумою."""
    with pytest.raises(ValidationError):
        CreateTransactionRequest(
            group_id=1,
            category_id=2,
            type="expense",
            amount=-100.0,
            currency="UAH"
        )


def test_create_transaction_schema_rejects_invalid_type():
    """Перевірка відхилення некоректного типу транзакції."""
    with pytest.raises(ValidationError):
        CreateTransactionRequest(
            group_id=1,
            category_id=2,
            type="transfer",  # Дозволено лише 'income' або 'expense'
            amount=50.0,
            currency="USD"
        )