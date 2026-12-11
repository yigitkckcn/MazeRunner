#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
if [ ! -d "$ROOT_DIR/out/main" ]; then
    "$ROOT_DIR/build.sh"
fi

exec java -cp "$ROOT_DIR/out/main" com.labirent.Main "$@"
