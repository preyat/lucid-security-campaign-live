# securityVulnerabilityRemediation

Three small, isolated synthetic services from a Connected Vehicle & Cloud engineering organisation, used for dependency and application-security remediation exercises. All data (VINs, customers, dealers, claims) is synthetic.

| Service | Stack | Purpose |
|---|---|---|
| [`vehicle-diagnostics`](vehicle-diagnostics/) | Java 17, Spring Boot 2.7, Maven | Ingest YAML diagnostic reports; vehicle health API; minimal web UI at `/` (Playwright tests in [`ui-tests/`](ui-tests/vehicle-diagnostics/)) |
| [`charging-notifications`](charging-notifications/) | Java 17, Spring Boot 2.7, Maven | Charging session events → customer notifications |
| [`warranty-reporting`](warranty-reporting/) | Python 3.11, FastAPI, pytest | Warranty claim intake and reporting |

```
telematics-gateway ─▶ vehicle-diagnostics ─▶ Service / Fleet tools
charging network   ─▶ charging-notifications ─▶ push / email
dealer systems     ─▶ warranty-reporting ─▶ parts-pricing (internal) ; ops reports
```

Each service builds and tests independently and has its own `.gitlab-ci.yml` (build, test, dependency scanning).

## Toolchain

| Tool | Version used |
|---|---|
| JDK | 17 |
| Maven | 3.6.3 |
| Python | 3.11 (via `uv`) |
| Trivy | 0.76.2 |
| OWASP dependency-check | 12.1.0 |
| pip-audit | 2.10.1 |

## Engineering infrastructure and security backlog (synthetic)

- Policies and service catalogue: [`engineering-handbook/`](engineering-handbook/)
- Scanner reports for the baseline, finding tickets and organisation Semgrep rules: [`security-findings/`](security-findings/)
- CI (GitHub Actions): [`.github/workflows/`](.github/workflows/)
