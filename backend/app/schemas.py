from pydantic import BaseModel, Field
from typing import Optional


class CreateTransactionRequest(BaseModel):
    group_id: int
    category_id: int
    type: str = Field(..., pattern="^(income|expense)$")
    amount: float = Field(..., gt=0)
    currency: str = Field(default="UAH", min_length=3, max_length=3)
    note: Optional[str] = None


class TransactionResponse(BaseModel):
    id: int
    group_id: int
    user_id: Optional[int]
    author_name: str
    category_id: Optional[int]
    type: str
    amount: float
    currency: str
    exchange_rate: float
    converted_amount: float
    note: Optional[str]
    transaction_date: int  # Unix timestamp у мілісекундах для Android


class GroupBalanceResponse(BaseModel):
    group_id: int
    title: str
    base_currency: str
    monthly_limit: Optional[float]
    total_income: float
    total_expense: float
    current_balance: float