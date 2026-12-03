#!/usr/bin/env bash
# End-to-end demo against the bundled lab target:
#   registers a researcher, configures the target, imports its OpenAPI spec, adds accounts,
#   runs a COMPARATIVE scan (baseline vs. ownership-aware) and prints the comparison.
#
# Prerequisites: the target API on :8081 and the scanner on :8080 are running; curl and jq.
# Usage: scripts/lab-demo.sh [PRESET] [DENIAL_STYLE]
#   e.g. scripts/lab-demo.sh MIXED OK_WITH_ERROR_BODY
# Optional: SCAN_OPTIONS='{"ownershipSources":["SPECIFICATION","RESPONSE"]}' for ablation runs.
set -euo pipefail

SCANNER="${SCANNER_URL:-http://localhost:8080}"
TARGET="${TARGET_URL:-http://localhost:8081}"
PRESET="${1:-MIXED}"
DENIAL="${2:-FORBIDDEN}"
RESEARCHER="${RESEARCHER:-researcher$RANDOM}"
PASSWORD="${RESEARCHER_PASSWORD:-Research@12345}"

json() { curl -fsS -H 'Content-Type: application/json' "$@"; }

echo "== Registering researcher $RESEARCHER"
json -X POST "$SCANNER/api/auth/register" \
  -d "{\"username\":\"$RESEARCHER\",\"email\":\"$RESEARCHER@example.org\",\"password\":\"$PASSWORD\"}" >/dev/null
TOKEN=$(json -X POST "$SCANNER/api/auth/login" \
  -d "{\"username\":\"$RESEARCHER\",\"password\":\"$PASSWORD\"}" | jq -r .accessToken)
auth() { json -H "Authorization: Bearer $TOKEN" "$@"; }

TARGET_BODY=$(jq -n --arg url "$TARGET" '{
  name: "SecureAPI lab target", baseUrl: $url, authorizationConfirmed: true,
  description: "Intentionally vulnerable student-records API",
  loginPath: "/api/auth/login", tokenJsonPath: "accessToken",
  identityPath: "/api/users/me", identityIdField: "id",
  resetPath: "/api/lab/reset", groundTruthPath: "/api/lab/ground-truth",
  ownershipMetadataPath: "/api/lab/ownership", scenarioPath: "/api/lab/scenario"}')

echo "== Creating target"
TARGET_ID=$(auth -X POST "$SCANNER/api/targets" -d "$TARGET_BODY" | jq -r .id)

echo "== Importing OpenAPI specification from the target"
auth -X POST "$SCANNER/api/targets/$TARGET_ID/spec/fetch" -d '{"url":"/v3/api-docs"}' \
  | jq -r '"   \(.endpointCount) endpoints, \(.testableCount) testable"' || true

echo "== Adding accounts"
for u in alice:Alice@12345 bob:Bob@12345 carol:Carol@12345; do
  auth -X POST "$SCANNER/api/targets/$TARGET_ID/accounts" -d "{\"label\":\"${u%%:*}\",\"role\":\"TEST_USER\",
    \"authType\":\"CREDENTIALS\",\"username\":\"${u%%:*}\",\"password\":\"${u#*:}\"}" >/dev/null
done
CONTROL_ID=$(auth -X POST "$SCANNER/api/targets/$TARGET_ID/accounts" -d '{"label":"lab-admin","role":"CONTROL",
  "authType":"CREDENTIALS","username":"admin","password":"Admin@12345"}' | jq -r .id)
auth -X PUT "$SCANNER/api/targets/$TARGET_ID" \
  -d "$(echo "$TARGET_BODY" | jq --argjson c "$CONTROL_ID" '. + {controlAccountId: $c}')" >/dev/null

echo "== Switching the target to scenario $PRESET / $DENIAL"
ADMIN_TOKEN=$(json -X POST "$TARGET/api/auth/login" -d '{"username":"admin","password":"Admin@12345"}' \
  | jq -r .accessToken)
json -X PUT "$TARGET/api/lab/scenario" -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d "{\"preset\":\"$PRESET\",\"denialStyle\":\"$DENIAL\"}" >/dev/null
unset ADMIN_TOKEN

echo "== Running comparative scan"
OPTIONS="${SCAN_OPTIONS:-}"
[ -n "$OPTIONS" ] || OPTIONS='{}'
SCAN_BODY=$(jq -n --argjson t "$TARGET_ID" --arg n "$PRESET / $DENIAL" --argjson o "$OPTIONS" \
  '{targetId: $t, mode: "COMPARATIVE", name: $n, options: $o}')
SCAN_ID=$(auth -X POST "$SCANNER/api/scans" -d "$SCAN_BODY" | jq -r .id)
while :; do
  SCAN=$(auth "$SCANNER/api/scans/$SCAN_ID")
  STATUS=$(echo "$SCAN" | jq -r .status)
  printf '\r   %-10s %3s%%  %-60s' "$STATUS" "$(echo "$SCAN" | jq -r .progress)" "$(echo "$SCAN" | jq -r .phase)"
  case "$STATUS" in COMPLETED|PARTIAL|FAILED|CANCELLED) break ;; esac
  sleep 1
done
echo
[ "$STATUS" = FAILED ] && { echo "$SCAN" | jq -r .errorMessage; exit 1; }

auth "$SCANNER/api/scans/$SCAN_ID/comparison" | jq -r '
  def row(r): r | "\(.approach)\t tests=\(.executedTests)\t pruned=\(.prunedTests)\t TP=\(.metrics.overall.truePositives)"
    + "\t FP=\(.metrics.overall.falsePositives)\t FN=\(.metrics.overall.falseNegatives)"
    + "\t P=\(.metrics.overall.precision)\t R=\(.metrics.overall.recall)\t F1=\(.metrics.overall.f1)"
    + "\t requests=\(.scannerRequests)";
  "Scenario: \(.scenario)", row(.baseline), row(.ownershipAware), "Deltas (aware - baseline): \(.deltas)"'
echo "Report: $SCANNER/api/reports/scans/$SCAN_ID.html (needs the bearer token)"
