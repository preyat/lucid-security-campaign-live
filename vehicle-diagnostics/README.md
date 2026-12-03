# vehicle-diagnostics

Ingests YAML diagnostic reports uploaded by the vehicle telematics gateway, keeps the report history per VIN, and exposes vehicle health for Service and Fleet tooling.

Owner: Connected Vehicle Platform team (`#cvp-diagnostics`).

## Architecture

```
telematics-gateway ──YAML──▶ POST /api/v1/diagnostics/reports
                                   │
                         DiagnosticReportParser (SnakeYAML)
                                   │
                           DiagnosticService ──▶ in-memory store (per VIN)
                                   │
       GET /api/v1/vehicles/{vin}/health | /diagnostics       export ──▶ diagnostics.report-dir
                                                    GET /api/v1/diagnostics/exports?name=
```

| Package | Responsibility |
|---|---|
| `parser` | YAML report format (load and dump); explicit global YAML tags such as `!!java.net.URL` are rejected with 400 (SEC-101) |
| `vin` | VIN format and check-digit validation |
| `service` | Ingest rules, health status, export |
| `web` | REST controllers and error mapping |

Health status precedence: any `CRITICAL` trouble code → `SERVICE_REQUIRED`; battery state of health below `diagnostics.battery-soh-degraded-threshold-pct` → `BATTERY_DEGRADED`; any other code → `ATTENTION`; otherwise `OK`.

## API

| Method | Path | Notes |
|---|---|---|
| POST | `/api/v1/diagnostics/reports` | Body: YAML report, `Content-Type: application/x-yaml` |
| GET | `/api/v1/vehicles/{vin}/diagnostics` | Reports, newest first |
| GET | `/api/v1/vehicles/{vin}/health` | 404 if no reports |
| POST | `/api/v1/vehicles/{vin}/diagnostics/export` | Writes latest report to the export directory |
| GET | `/api/v1/diagnostics/exports?name=` | Downloads an exported report |

Report format example: `src/test/resources/reports/air-touring-critical.yaml`.

## Development

Requirements: JDK 17, Maven 3.6+.

```bash
mvn test                      # unit + integration tests
mvn spring-boot:run           # http://localhost:8081
DIAGNOSTICS_REPORT_DIR=/tmp/vd-reports mvn spring-boot:run
```

```bash
curl -X POST localhost:8081/api/v1/diagnostics/reports \
  -H 'Content-Type: application/x-yaml' \
  --data-binary @src/test/resources/reports/air-touring-critical.yaml
curl localhost:8081/api/v1/vehicles/SYNEV1AA1RA900101/health
```

## Web interface

`mvn spring-boot:run` also serves a minimal web UI at http://localhost:8081/ (static HTML/JS in `src/main/resources/static`, no frontend build). It uses only the REST API above:

| UI step | Endpoint(s) |
|---|---|
| Upload a YAML report (file picker or paste) | `POST /api/v1/diagnostics/reports` |
| View parsed results for a VIN: health and report history with trouble codes | `GET /api/v1/vehicles/{vin}/health`, `GET /api/v1/vehicles/{vin}/diagnostics` |
| Export and download the latest report | `POST /api/v1/vehicles/{vin}/diagnostics/export`, then `GET /api/v1/diagnostics/exports?name=` |

Sample reports to upload: `src/test/resources/reports/*.yaml`.

### Browser tests (Playwright, Python)

`ui-tests/vehicle-diagnostics/` (at the repository root) holds pytest-playwright tests. They start the packaged jar on a free port with a temporary `DIAGNOSTICS_REPORT_DIR`, then upload, view and download through the UI. Run from the repository root:

```bash
(cd vehicle-diagnostics && mvn -B -DskipTests package)
cd ui-tests/vehicle-diagnostics
python3.11 -m venv .venv && .venv/bin/pip install -r requirements.txt
.venv/bin/python -m playwright install chromium     # or skip and use an installed Chrome:
.venv/bin/python -m pytest                          #   PLAYWRIGHT_CHROME_PATH=$(command -v google-chrome) .venv/bin/python -m pytest
```

Other options: `--headed` to watch the browser, `--browser-channel chrome` to use a system Google Chrome (as CI does), and `VD_BASE_URL=http://localhost:8081` to test a service that is already running instead of starting the jar. CI runs these tests in the `vd-ui-tests` job, which is not a required check.

All VINs and reports in this repository are synthetic (WMI `SYN` is not an assigned manufacturer code).
