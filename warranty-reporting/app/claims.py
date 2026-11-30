import csv
import io
from collections import defaultdict
from decimal import Decimal
from pathlib import Path

from pydantic import ValidationError

from app.models import ClaimsReport, ClaimStatus, ComponentSummary, ImportResult, WarrantyClaim

LABOR_RATE_USD = Decimal("185.00")


class ClaimStore:
    def __init__(self) -> None:
        self._claims: dict[str, WarrantyClaim] = {}

    def load_csv(self, text: str) -> ImportResult:
        imported, rejected = 0, []
        for row_number, row in enumerate(csv.DictReader(io.StringIO(text)), start=2):
            try:
                claim = WarrantyClaim(**row)
            except ValidationError:
                rejected.append(row_number)
                continue
            self._claims[claim.claim_id] = claim
            imported += 1
        return ImportResult(imported=imported, rejected_rows=rejected)

    def load_file(self, path: Path) -> ImportResult:
        return self.load_csv(path.read_text(encoding="utf-8"))

    def get(self, claim_id: str) -> WarrantyClaim | None:
        return self._claims.get(claim_id)

    def all(self) -> list[WarrantyClaim]:
        return list(self._claims.values())


def claim_cost(claim: WarrantyClaim) -> Decimal:
    return claim.parts_cost_usd + claim.labor_hours * LABOR_RATE_USD


def build_report(claims: list[WarrantyClaim], model: str | None = None, top_n: int = 5) -> ClaimsReport:
    selected = [c for c in claims if model is None or c.model == model]
    decided = [c for c in selected if c.status in (ClaimStatus.APPROVED, ClaimStatus.PAID, ClaimStatus.REJECTED)]
    approved = [c for c in decided if c.status != ClaimStatus.REJECTED]

    by_component: dict[str, list[WarrantyClaim]] = defaultdict(list)
    for claim in approved:
        by_component[claim.component].append(claim)
    components = sorted(
        (
            ComponentSummary(
                component=name,
                claim_count=len(items),
                total_cost_usd=sum((claim_cost(c) for c in items), Decimal("0")),
            )
            for name, items in by_component.items()
        ),
        key=lambda s: (-s.total_cost_usd, s.component),
    )

    return ClaimsReport(
        model=model,
        claim_count=len(selected),
        approved_count=len(approved),
        rejected_count=len(decided) - len(approved),
        approval_rate_pct=round(100.0 * len(approved) / len(decided), 1) if decided else 0.0,
        total_cost_usd=sum((claim_cost(c) for c in approved), Decimal("0")),
        top_components=components[:top_n],
    )
