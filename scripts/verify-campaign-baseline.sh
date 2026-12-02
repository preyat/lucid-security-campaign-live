#!/usr/bin/env bash
# Checks that a checkout contains the unmodified vulnerable baseline and that the
# six campaign findings are still detected. Usage: scripts/verify-campaign-baseline.sh [checkout-dir]
set -uo pipefail
DIR=$(cd "${1:-.}" && pwd) || { echo "checkout dir not found: ${1:-.}"; exit 2; }
cd "$DIR" || exit 2
RULES="$DIR/security-findings/semgrep-rules/cvc-org-rules.yml"
BASE=vulnerable-baseline
# Paths added after the baseline that contain no vulnerable code (web UI and its docs); the scans below still run on them.
UI_ONLY=(':(exclude)vehicle-diagnostics/src/main/resources/static' ':(exclude)vehicle-diagnostics/README.md')
fail=0; ok(){ echo "PASS  $*"; }; bad(){ echo "FAIL  $*"; fail=1; }

git rev-parse -q --verify "$BASE^{commit}" >/dev/null || { echo "tag $BASE missing (git fetch --tags)"; exit 2; }
for s in vehicle-diagnostics charging-notifications warranty-reporting; do
  want=$(git rev-parse "$BASE:$s")
  if git diff --quiet "$BASE" -- "$s" "${UI_ONLY[@]}" && [ -z "$(git ls-files --others --exclude-standard -- "$s" "${UI_ONLY[@]}")" ]; then
    extra=$(git diff --name-only "$BASE" -- "$s" | wc -l | tr -d ' ')
    ok "$s working tree = $BASE ($want)$([ "$extra" -gt 0 ] && echo ", plus $extra UI-only file(s)")"
  else
    bad "$s working tree differs from $BASE: $(git diff --name-only "$BASE" -- "$s" "${UI_ONLY[@]}"; git ls-files --others --exclude-standard -- "$s" "${UI_ONLY[@]}" | tr '\n' ' ')"
  fi
done

TRIVY_DB="${TRIVY_CACHE_DIR:-${XDG_CACHE_HOME:-$HOME/.cache}/trivy}/db/trivy.db"
if [ -f "$TRIVY_DB" ]; then TRIVY_DB_FLAG=--skip-db-update; else TRIVY_DB_FLAG=; echo "INFO  no cached Trivy DB at $TRIVY_DB; Trivy will download the current DB"; fi
trivy_has(){ (cd "$1" && trivy fs --scanners vuln $TRIVY_DB_FLAG -q -f json . 2>/dev/null) | jq -e --arg id "$2" '[.Results[]?.Vulnerabilities[]?|select(.VulnerabilityID==$id)]|length>0' >/dev/null; }
trivy_has vehicle-diagnostics CVE-2022-1471      && ok "SEC-101 Trivy CVE-2022-1471"      || bad "SEC-101 Trivy CVE-2022-1471 not reported"
(cd vehicle-diagnostics && grype dir:. -q -o json 2>/dev/null; true) | jq -e '[.matches[]|select(.vulnerability.id=="GHSA-mjmj-j48q-9wg2")]|length>0' >/dev/null \
                                                 && ok "SEC-102 Grype GHSA-mjmj-j48q-9wg2" || bad "SEC-102 Grype GHSA-mjmj-j48q-9wg2 not reported"
trivy_has charging-notifications CVE-2023-46589  && ok "SEC-103 Trivy CVE-2023-46589"     || bad "SEC-103 Trivy CVE-2023-46589 not reported"
n=$(semgrep scan --config "$RULES" --metrics off -q --json vehicle-diagnostics/src charging-notifications/src 2>/dev/null | jq '[.results[]|select(.check_id|endswith("cvc-java-file-from-request-parameter"))]|length')
[ "${n:-0}" -gt 0 ] && ok "SEC-104 Semgrep path-from-request-parameter ($n)" || bad "SEC-104 Semgrep rule did not fire"
(cd warranty-reporting && pip-audit -r requirements.txt -f json 2>/dev/null; true) | jq -e '[.dependencies[].vulns[]?|select(.aliases|index("CVE-2024-53981"))]|length>0' >/dev/null \
                                                 && ok "SEC-105 pip-audit CVE-2024-53981"   || bad "SEC-105 pip-audit CVE-2024-53981 not reported"
n=$(semgrep scan --config "$RULES" --metrics off -q --json warranty-reporting/app 2>/dev/null | jq '[.results[]|select(.check_id|endswith("cvc-python-tls-hostname-verification-disabled"))]|length')
[ "${n:-0}" -gt 0 ] && ok "SEC-106 Semgrep tls-hostname-verification-disabled ($n)" || bad "SEC-106 Semgrep rule did not fire"
exit $fail
