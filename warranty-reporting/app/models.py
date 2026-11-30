from datetime import date
from decimal import Decimal
from enum import Enum

from pydantic import BaseModel, Field


class ClaimStatus(str, Enum):
    SUBMITTED = "SUBMITTED"
    APPROVED = "APPROVED"
    REJECTED = "REJECTED"
    PAID = "PAID"


class WarrantyClaim(BaseModel):
    claim_id: str = Field(pattern=r"^WC-\d{4}-\d{6}$")
    vin: str = Field(pattern=r"^[A-HJ-NPR-Z0-9]{17}$")
    model: str
    model_year: int = Field(ge=2021, le=2027)
    dealer_code: str
    repair_date: date
    odometer_km: int = Field(ge=0)
    component: str
    labor_op: str
    part_number: str
    labor_hours: Decimal = Field(ge=0)
    parts_cost_usd: Decimal = Field(ge=0)
    status: ClaimStatus


class ComponentSummary(BaseModel):
    component: str
    claim_count: int
    total_cost_usd: Decimal


class ClaimsReport(BaseModel):
    model: str | None
    claim_count: int
    approved_count: int
    rejected_count: int
    approval_rate_pct: float
    total_cost_usd: Decimal
    top_components: list[ComponentSummary]


class ImportResult(BaseModel):
    imported: int
    rejected_rows: list[int]
