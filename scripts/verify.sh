#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export PORT="${PORT:-18080}"
TMP="$(mktemp -d)"
export MINICASE_ROOT="$PWD" MINICASE_DB="$TMP/minicase.db"
URL="http://127.0.0.1:$PORT"
mkdir -p test-results

if curl -fs "$URL/health" >/dev/null 2>&1; then echo "Port $PORT is in use"; exit 1; fi
mvn -B -q -f app/pom.xml package
java -jar app/target/minicase.jar > test-results/service.log 2>&1 &
APP=$!
trap 'kill $APP 2>/dev/null || true; rm -rf "$TMP"' EXIT

# Waits for startup only; no test is ever retried.
curl -fsS --retry 60 --retry-delay 1 --retry-connrefused "$URL/health" >/dev/null
mvn -B -f tests/pom.xml test -DbaseUrl="$URL" -DdbPath="$MINICASE_DB" "$@"