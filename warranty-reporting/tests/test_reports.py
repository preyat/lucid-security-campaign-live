from decimal import Decimal

from app.claims import ClaimStore, build_report, claim_cost

CSV = """claim_id,vin,model,model_year,dealer_code,repair_date,odometer_km,component,labor_op,part_number,labor_hours,parts_cost_usd,status
WC-2026-900001,SYNEV1AA1RA900101,Aurora,2024,DLR-CA-014,2026-03-02,28110,HV Battery,LOP-BAT-140,PN-1048830-02,2.0,612.40,PAID
WC-2026-900002,SYNEV1AB2RA900102,Aurora,2024,DLR-CA-027,2026-04-18,31877,Charge Port,LOP-CHP-006,PN-2210519-00,1.1,238.75,REJECTED
WC-2026-900003,SYNEV2CA8SA900203,Meridian,2025,DLR-WA-011,2026-05-09,12044,HV Battery,LOP-BAT-112,PN-1048821-00,6.5,4180.00,APPROVED
WC-2026-900004,SYNEV2CB9SA900204,Meridian,2025,DLR-NY-008,2026-06-21,9810,Infotainment,LOP-INF-015,PN-5501933-01,1.4,980.00,SUBMITTED
"""


def _store() -> ClaimStore:
    store = ClaimStore()
    store.load_csv(CSV)
    return store


def test_claim_cost_includes_labor_at_standard_rate():
    claim = _store().get("WC-2026-900001")
    assert claim_cost(claim) == Decimal("612.40") + Decimal("2.0") * Decimal("185.00")


def test_report_counts_only_decided_claims_in_approval_rate():
    report = build_report(_store().all())
    assert report.claim_count == 4
    assert report.approved_count == 2
    assert report.rejected_count == 1
    assert report.approval_rate_pct == 66.7


def test_report_ranks_components_by_cost():
    report = build_report(_store().all())
    assert [c.component for c in report.top_components] == ["HV Battery"]
    assert report.top_components[0].claim_count == 2
    assert report.total_cost_usd == Decimal("6364.90")


def test_report_filters_by_model():
    report = build_report(_store().all(), model="Meridian")
    assert report.claim_count == 2
    assert report.approved_count == 1
    assert report.rejected_count == 0


def test_invalid_rows_are_rejected_with_row_numbers():
    bad = CSV.replace("SYNEV1AB2RA900102", "SYNEV1AB2RA90010")
    result = ClaimStore().load_csv(bad)
    assert result.imported == 3
    assert result.rejected_rows == [3]
