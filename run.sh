#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

if [ -z "${DISPLAY:-}" ] && [ -n "${WAYLAND_DISPLAY:-}" ]; then
  export DISPLAY=:0
fi

exec mvn -q compile exec:java -Dexec.args="$*"
