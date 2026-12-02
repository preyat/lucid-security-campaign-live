# POL-SEC-002 — Finding prioritisation (SYNTHETIC)

Owner: Product Security (synthetic) · Version 1.0

Findings are worked in order of **priority score**. Ties are broken by the earliest SLA due date.

| Factor | Values (points) | Source |
|---|---|---|
| Severity (POL-SEC-001) | Critical 40 · High 30 · Medium 15 · Low 5 | Severity of record |
| Exposure | Internet-facing 25 · Partner/B2B 15 · Internal only 5 · **Unknown 20** | Service catalogue `exposure` |
| Exploitability | On CISA KEV 20 · EPSS ≥ 10% 15 · Public PoC 10 · None known 0 | KEV, EPSS, advisory |
| Reachability | Vulnerable code path confirmed reachable 10 · Not assessed 5 · Shown unreachable 0 | Engineer investigation |
| Service criticality | Tier 1 15 · Tier 2 10 · Tier 3 5 · **Unknown 10** | Service catalogue `tier` |
| SLA pressure | Overdue 20 · Due within 7 days 10 · Otherwise 0 | Tracker |

Rules:
- An unknown value scores close to the worst case. A missing catalogue entry is itself a finding for the owning team.
- **Duplicates:** findings for the same package, version and advisory (counting CVE/GHSA aliases) are linked to one primary ticket. The duplicate is closed as *Duplicate* and keeps its scanner evidence.
- Reachability may lower priority but never changes the severity of record.
