#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT_MAIN="$ROOT_DIR/out/main"
OUT_TEST="$ROOT_DIR/out/test"
JUNIT_JAR="$ROOT_DIR/lib/junit-platform-console-standalone-1.11.4.jar"

mkdir -p "$OUT_MAIN" "$OUT_TEST"

echo "[1/2] Ana uygulama derleniyor..."
find "$ROOT_DIR/src/main/java" -name "*.java" -print0 | xargs -0 javac --release 17 -encoding UTF-8 -d "$OUT_MAIN"

echo "[2/2] JUnit 5 testleri derleniyor..."
find "$ROOT_DIR/src/test/java" -name "*.java" -print0 | xargs -0 javac --release 17 -encoding UTF-8 -cp "$OUT_MAIN:$JUNIT_JAR" -d "$OUT_TEST"

echo "Derleme başarıyla tamamlandı!"
