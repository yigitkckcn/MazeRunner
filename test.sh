#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
JUNIT_JAR="$ROOT_DIR/lib/junit-platform-console-standalone-1.11.4.jar"

"$ROOT_DIR/build.sh"

echo ""
echo "JUnit 5 Test Senaryoları çalıştırılıyor..."
java -jar "$JUNIT_JAR" execute \
    --class-path "$ROOT_DIR/out/main:$ROOT_DIR/out/test" \
    --scan-class-path \
    --details=tree
