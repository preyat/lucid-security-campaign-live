"""Regenerates data/claims.csv. All VINs, dealers and claims are synthetic (WMI 'SYN' is not assigned)."""

import csv
import random
from datetime import date, timedelta
from pathlib import Path

SEED = 20261130
YEAR_CODES = {2023: "P", 2024: "R", 2025: "S", 2026: "T"}
MODELS = {"EV1": "Aurora", "EV2": "Meridian"}
DEALERS = ["DLR-CA-014", "DLR-CA-027", "DLR-AZ-003", "DLR-WA-011", "DLR-NY-008", "DLR-TX-019"]
# component, labor op, part number, labor hours, parts cost
REPAIRS = [
    ("HV Battery", "LOP-BAT-112", "PN-1048821-00", 6.5, 4180.00),
    ("HV Battery", "LOP-BAT-140", "PN-1048830-02", 2.0, 612.40),
    ("Onboard Charger", "LOP-OBC-021", "PN-2210477-01", 3.2, 1895.00),
    ("Charge Port", "LOP-CHP-006", "PN-2210519-00", 1.1, 238.75),
    ("Drive Unit", "LOP-DU-310", "PN-3302214-03", 8.0, 5620.00),
    ("Thermal System", "LOP-THM-044", "PN-4407102-00", 2.6, 744.10),
    ("Infotainment", "LOP-INF-015", "PN-5501933-01", 1.4, 980.00),
    ("Body Electrical", "LOP-BEL-072", "PN-6604411-00", 0.9, 156.30),
]
TRANSLIT = {**{c: i + 1 for i, c in enumerate("ABCDEFGH")}, **dict(zip("JKLMN", range(1, 6))), "P": 7, "R": 9,
            **dict(zip("STUVWXYZ", range(2, 10)))}
WEIGHTS = [8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2]


def with_check_digit(vin: str) -> str:
    total = sum((int(c) if c.isdigit() else TRANSLIT[c]) * w for c, w in zip(vin, WEIGHTS))
    r = total % 11
    return vin[:8] + ("X" if r == 10 else str(r)) + vin[9:]


def main() -> None:
    rng = random.Random(SEED)
    rows = []
    for i in range(1, 61):
        line = rng.choice(list(MODELS))
        model_year = rng.choice([2023, 2024, 2025, 2026])
        vin = with_check_digit(f"SYN{line}AA0{YEAR_CODES[model_year]}A9{i:05d}")
        in_service = date(model_year - 1, 10, 1) + timedelta(days=rng.randint(0, 200))
        repair_date = min(in_service + timedelta(days=rng.randint(20, 900)), date(2026, 11, 20))
        if repair_date <= in_service:
            repair_date = in_service + timedelta(days=14)
        age_days = (repair_date - in_service).days
        odometer = int(age_days * rng.uniform(25, 60))
        component, lop, part, hours, cost = rng.choice(REPAIRS)
        status = rng.choices(["APPROVED", "PAID", "REJECTED", "SUBMITTED"], weights=[30, 45, 12, 13])[0]
        rows.append({
            "claim_id": f"WC-{repair_date.year}-{100000 + i:06d}",
            "vin": vin,
            "model": MODELS[line],
            "model_year": model_year,
            "dealer_code": rng.choice(DEALERS),
            "repair_date": repair_date.isoformat(),
            "odometer_km": odometer,
            "component": component,
            "labor_op": lop,
            "part_number": part,
            "labor_hours": f"{hours:.1f}",
            "parts_cost_usd": f"{cost:.2f}",
            "status": status,
        })
    out = Path(__file__).with_name("claims.csv")
    with out.open("w", newline="", encoding="utf-8") as fh:
        writer = csv.DictWriter(fh, fieldnames=list(rows[0]), lineterminator="\n")
        writer.writeheader()
        writer.writerows(rows)


if __name__ == "__main__":
    main()
