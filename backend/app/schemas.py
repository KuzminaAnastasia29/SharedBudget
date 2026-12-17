from pydantic import BaseModel, Field
from typing import List, Optional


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


class CategoryResponse(BaseModel):
    id: int
    name: str
    type: str
    icon_name: Optional[str]
    color_hex: str


class CreateGoalRequest(BaseModel):
    title: str = Field(..., min_length=1, max_length=100)
    target_amount: float = Field(..., gt=0)
    deadline: Optional[str] = None  # YYYY-MM-DD


class ContributeGoalRequest(BaseModel):
    amount: float = Field(..., gt=0)


class GoalResponse(BaseModel):
    id: int
    group_id: int
    title: str
    target_amount: float
    current_amount: float
    deadline: Optional[str]


class GroupMemberResponse(BaseModel):
    user_id: int
    username: str
    email: str
    role: str


class GroupDetailsResponse(BaseModel):
    id: int
    title: str
    description: Optional[str]
    base_currency: str
    monthly_limit: Optional[float]
    invite_code: str
    members: List[GroupMemberResponse]