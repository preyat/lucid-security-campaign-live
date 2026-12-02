---
name: lucid-security-remediation
description: Take one security finding (a GitHub Issue labelled `security`) from triage to a policy-compliant, evidence-backed pull request, or to a documented escalation, under the engineering-handbook policies.
---

# Security finding remediation (one ticket per session)

Use this skill when you are given **one** GitHub Issue labelled `security` for a service in this repository. Work only that finding. The output is either **a pull request with POL-ENG-005 evidence** or **an escalation comment** (POL-SEC-006). Never both a code change and an unresolved stop condition.

Sources of truth (read them, do not rely on memory):

| File | Use |
|---|---|
| `engineering-handbook/policies/POL-SEC-001-*.md` | Severity of record, SLA, what "remediated" means |
| `engineering-handbook/policies/POL-SEC-002-*.md` | Priority score, duplicates, reachability |
| `engineering-handbook/policies/POL-ENG-003-*.md` | Approved dependency sources and pinning |
| `engineering-handbook/policies/POL-ENG-004-*.md` | API/event contract compatibility |
| `engineering-handbook/policies/POL-ENG-005-*.md` | Required tests and evidence |
| `engineering-handbook/policies/POL-SEC-006-*.md` | Approval, stop and escalation rules |
| `engineering-handbook/service-catalogue.yaml` | Owner, exposure, tier, test coverage, consumers, contracts |
| `security-findings/tickets/` | Ticket source text (issue body mirrors it) |
| `security-findings/reports/<service>/` | Baseline scanner output referenced by the ticket |
| `docs/platform-setup.md` | Required CI checks and branch protection |

Do **not** open `VALIDATION_REPORT.md`, `evidence/` or other branches' fix commits if they exist. Derive the fix yourself from the advisory, the code and the policies.

## Hard rules
- Open a PR; **never merge, approve, or push to the default branch**. Do not change branch protection, CI security jobs, scanner configuration or `security-findings/semgrep-rules/` (POL-SEC-006).
- One finding per branch and PR. Do not "also fix" other findings; list them as residual instead.
- Evidence is real command output, never a paraphrase (POL-ENG-005).
- Do not lower a severity. Reachability may lower priority, never severity (POL-SEC-001, POL-SEC-002).
- Work out the repository from `git remote get-url origin` / `gh repo view --json nameWithOwner,defaultBranchRef`; do not hard-code it.

## 1. Read the ticket and the evidence
```bash
gh issue view <N> --comments                       # the finding, labels, prior discussion
ls security-findings/reports/<service>/            # trivy / grype / pip-audit / dependency-check / semgrep reports
```
Record: service, component and installed version (or file/rule for code findings), every advisory ID and alias (CVE, GHSA, PYSEC), scanners named in "Detected", detection date, and any "Context gaps".
Pull the matching entry out of each report (e.g. `jq` over the JSON, or the SARIF `results`) so you can quote it later.

**Duplicates** (POL-SEC-002): if another ticket covers the same package, version and advisory (counting aliases), decide which is the **primary**: the one a ticket already names as primary (e.g. a `Duplicates` field listing the other), otherwise the earliest-detected / most complete one.
- This ticket is the **duplicate**: stop, link the primary, recommend closing as *Duplicate* keeping its scanner evidence, and do not change code.
- This ticket is the **primary**: continue. Cite the duplicate's scanner too, and re-run it in step 7 so the after-evidence covers both tickets.

## 2. Severity, SLA and priority
1. **Severity of record** (POL-SEC-001): NVD CVSS v3.x base severity if it exists, else GHSA / vendor / CNA. If scanners disagree, take the **highest**. Context (internet exposure, KEV) may raise it, never lower it.
   **No advisory rating** (application-code or configuration findings with no CVE/GHSA, ticket says "not yet rated"): a scanner level such as Semgrep `ERROR` is not a severity. Score a CVSS v3.1 base vector yourself from the code and catalogue exposure, label it **provisional**, use it for the SLA and priority below, and list "Product Security to record the severity of record" under approvals needed. Do not block the fix on this alone.
2. **SLA due date** = detection date + target for that severity (Critical 7 d / High 30 d / Medium 90 d / Low next maintenance; mitigation targets per POL-SEC-001). If the target will be missed, Product Security approval is required — say so in the PR/issue.
3. **Priority score** (POL-SEC-002): severity + exposure + exploitability (check CISA KEV, EPSS, public PoC) + reachability + tier + SLA pressure. Unknown catalogue values score near worst case (exposure unknown = 20, tier unknown = 10). Show the arithmetic.

Look the service up in `service-catalogue.yaml` (`owner_team`, `on_call`, `exposure`, `tier`, `deployment`, `test_coverage`, `consumers`, `contracts`, `upstream_dependencies`).

## 3. Reachability
- **Dependency finding:** confirm the vulnerable artefact is actually on the runtime classpath / installed set (`mvn dependency:tree -Dincludes=<groupId>:<artifactId>`, `pip show`, `uv pip tree`), how it gets there (direct, transitive, BOM-managed), and whether the application calls the vulnerable API or feature described by the advisory. Cite file:line.
- **Code finding:** trace the flagged source → sink path from an external entry point (controller, route, event listener) and note which input is attacker-controlled.
- Classify as *confirmed reachable* / *not assessed* / *shown unreachable*, with evidence. "Unreachable" still needs remediation within SLA unless an exception is approved (POL-SEC-006).

## 4. Stop and escalate (check before writing code)
Stop, comment on the issue, and leave the ticket *Blocked – needs owner* when any of these hold (POL-SEC-006):
1. The catalogue has no owner, or no deployment / exposure information, for the affected service **or the integration the fix touches**.
2. The finding depends on infrastructure or configuration not in the repository (certificates, CA bundles, network topology, service mesh).
3. The fix could break a consumer or upstream system you cannot test.
4. Two sources of truth disagree (catalogue vs code, ticket vs scanner, docs vs config).

Also stop for Product Security / owner approval before changing code if the fix needs a **major-version or major framework upgrade**, a **breaking contract change** (POL-ENG-004 §4), weakens a security control, or the finding should be *Accepted risk / Won't fix / False positive*.

Escalation comment must contain: the open question(s), the evidence, who should answer (team/channel/on-call from the catalogue, or "not recorded"), today's date, the computed severity/SLA/priority, and the safe options you see with their trade-offs. Do not open a code PR that pre-empts the decision.

## 5. Choose a compliant fix
- **Dependency:** use the smallest change that removes the vulnerable version: a released (non-snapshot, non-pre-release) version from the approved ecosystem source (POL-ENG-003), pinned exactly (no ranges). Prefer the same major line. For a version managed by a framework BOM (e.g. Spring Boot dependency management), an override is allowed only if documented in the PR and covered by tests. New direct dependencies need a licence (no AGPL), maintenance and advisory review. Check the candidate version itself against the advisory databases before choosing it. For Python, edit `pyproject.toml` and regenerate the lock: `uv pip compile pyproject.toml --extra dev --python-version 3.11 -o requirements.txt`.
- **Application code:** fix the root cause at the sink or trust boundary using existing project patterns; do not suppress the scanner rule or add ignore comments.
- **Contracts** (POL-ENG-004): compare serialised output (field names, date formats, null handling, status codes, error shapes) before and after, against `docs/contracts/` and the catalogue `contracts`. Tightened input validation is a behaviour change: list it and assess consumer impact. Anything breaking → stop (step 4).

## 6. Tests first
- **Application-code finding:** write a test that reproduces the vulnerability, run it, and capture the **failing** output before changing the code. Commit the test first if practical so the history shows red → green.
- **`test_coverage: limited` services:** capture behavioural evidence (tests or recorded requests/outputs) of the touched path **before** the change.
- **Dependency finding:** add or extend a test that exercises the upgraded library's use in this service where one is missing, and capture `mvn dependency:tree` / `pip freeze` before the change.

## 7. Commands
Java services (`vehicle-diagnostics`, `charging-notifications`), from the service directory:
```bash
mvn -B -ntp -s ../.github/maven-settings.xml test
mvn -B -ntp -s ../.github/maven-settings.xml dependency:tree
mvn -B -ntp -s ../.github/maven-settings.xml -DskipTests package
```
Python service (`warranty-reporting`):
```bash
uv venv --python 3.11 .venv
uv pip install --python .venv/bin/python -r requirements.txt
.venv/bin/python -m pytest -v
uv pip freeze --python .venv/bin/python
```
Scanners — re-run **every scanner named in the ticket**, same tool and version as the ticket, plus the service's CI scan set:
```bash
# Java: populate ~/.m2 first or Trivy cannot read parent POMs/BOMs
mvn -B -ntp -s ../.github/maven-settings.xml dependency:resolve
trivy fs --scanners vuln --exit-code 0 -f json -o trivy.json . && trivy convert -f table trivy.json
grype dir:. -o table -o json=grype.json
# Python
pip-audit -r requirements.txt --no-deps --disable-pip -f json -o pip-audit.json
# Code findings (src for Java, app for Python)
semgrep scan --metrics off --config ../security-findings/semgrep-rules/cvc-org-rules.yml src
```
OWASP Dependency-Check needs an NVD API key; it runs in CI only on `main`. If the ticket names it and you have no key, say so and rely on the other named scanners, noting it as a gap.

Do not commit scanner output files or `target/` / `.venv/` into the service directories unless the repo already tracks them.

### Gotchas
- **Maven Central returns HTTP 429 / stalls** from VMs and CI runners: always pass `-s ../.github/maven-settings.xml` (Google Cloud Storage mirror of Maven Central). If you use `~/.m2/settings.xml` instead, point it at the same mirror.
- **Trivy on Maven projects** needs `mvn dependency:resolve` first; otherwise BOM-managed versions are missing or wrong.
- Vulnerability DB dates change results: record `trivy --version` (DB date) and `grype db status`; compare like with like.
- pip-audit's report can list the same advisory more than once; match on the advisory ID/alias the ticket tracks.

## 8. Pull request
Branch: `fix/<ticket-id>-<short-slug>` (or the session's default branch naming). Target: the session instructions' base branch if given; otherwise, in a live campaign (an open, protected `campaign/clean` branch exists: `git ls-remote --heads origin campaign/clean`, see `docs/platform-setup.md` and `docs/campaign-environments.md`), target `campaign/clean`; otherwise the repository **default branch** (`gh repo view --json defaultBranchRef`). Branch from the same base you target. Title: `<ticket-id>: <what changed> (<service>)`. Reference the issue (`Refs #N`; do not auto-close).

PR body (POL-ENG-005 — real output in collapsible `<details>` blocks):
1. **Finding** — ticket, advisory IDs/aliases, component/rule, severity of record with source, SLA due date, priority score with breakdown.
2. **Reachability** — classification and evidence (file:line, dependency path).
3. **Change** — what and why; for BOM overrides, the documented justification; dependency sources/pinning per POL-ENG-003.
4. **Tests** — failing-before and passing-after output (code findings); behavioural evidence for limited-coverage services; full service suite output after.
5. **Scanner before/after** — before from the ticket/report, after from the **same scanner**, showing the advisory gone.
6. **Dependency tree before/after** (dependency findings).
7. **Contract impact statement** (POL-ENG-004): unchanged / additive / behaviour change with consumer impact.
8. **Residual findings** — anything the after-scan still reports, each with an existing or proposed ticket.
9. **Approvals needed** — owning-team CODEOWNERS review, plus Product Security if any POL-SEC-006 trigger applies.

Then wait for the required CI checks (`<prefix>-build`, `-unit-tests`, `-integration-tests`, `-security-scan`; see `docs/platform-setup.md`), fix failures, and comment on the issue with the PR link and status. Leave merging to a human.
