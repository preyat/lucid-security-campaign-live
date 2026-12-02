# AGENTS.md

Synthetic Connected Vehicle & Cloud services used for a security remediation campaign. All data is synthetic.

## Layout

| Path | Contents |
|---|---|
| `vehicle-diagnostics/` | Java 17, Spring Boot 2.7, Maven. YAML diagnostic report upload, vehicle health API, export download; static web UI at `/` (port 8081). |
| `charging-notifications/` | Java 17, Spring Boot 2.7, Maven. Charging events to customer notifications. Contracts in `docs/contracts/`. |
| `warranty-reporting/` | Python 3.11, FastAPI, pytest. Warranty claim intake; calls internal parts-pricing. |
| `engineering-handbook/` | Policies (POL-SEC-001/002/006, POL-ENG-003/004/005) and `service-catalogue.yaml` (owners, exposure, data). |
| `security-findings/tickets/` | SEC-101..SEC-106 source text (also GitHub Issues labelled `security`). |
| `security-findings/reports/` | Baseline scanner output per service. `semgrep-rules/cvc-org-rules.yml` = organisation Semgrep rules. |
| `ui-tests/vehicle-diagnostics/` | Playwright browser tests for the web UI. |
| `scripts/verify-campaign-baseline.sh` | Checks services match tag `vulnerable-baseline` and all six findings still reproduce. Expected to fail once findings are remediated. |
| `.agents/skills/lucid-security-remediation/` | Skill for working one security finding end to end. Use it for any SEC ticket. |

## Commands

```bash
(cd vehicle-diagnostics && mvn -B -ntp -s ../.github/maven-settings.xml test)
(cd charging-notifications && mvn -B -ntp -s ../.github/maven-settings.xml test)
(cd warranty-reporting && .venv/bin/python -m pytest)
trivy fs --scanners vuln <service-dir>; grype dir:<service-dir>; (cd warranty-reporting && pip-audit -r requirements.txt)
semgrep --config security-findings/semgrep-rules/cvc-org-rules.yml <service-dir>
(cd vehicle-diagnostics && mvn -B -q -s ../.github/maven-settings.xml -DskipTests package) && (cd ui-tests/vehicle-diagnostics && ~/.venvs/vd-ui-tests/bin/python -m pytest)
```

## Rules

- One finding per branch and PR; branch name contains the SEC ID. Never merge; a human approves (CODEOWNERS, `main` ruleset).
- Before starting a finding, check for an open PR, branch or issue comment for the same SEC ID; if one exists, stop and comment instead.
- Follow POL-SEC-006: stop and escalate on unknown owner or exposure, major upgrades, breaking contracts or untestable consumers.
- Dependencies only from approved sources (POL-ENG-003). Maven Central returns 429 on Devin VMs: use `-s ../.github/maven-settings.xml` (GCS mirror). Run `mvn dependency:resolve` before Trivy.
- PR bodies carry POL-ENG-005 evidence: before/after scanner output and test results.
