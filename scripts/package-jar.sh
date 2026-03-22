#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT/frontend"
npm ci 2>/dev/null || npm install
npm run build
rm -rf "$ROOT/backend/src/main/resources/static"
mkdir -p "$ROOT/backend/src/main/resources/static"
cp -R dist/. "$ROOT/backend/src/main/resources/static/"
cd "$ROOT/backend"
mvn -q package -DskipTests
echo "JAR: $ROOT/backend/target/us-intraday-api-1.0.0.jar"
