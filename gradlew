#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
if [ -x gradle/wrapper/gradle-wrapper.jar ]; then
  exec java -jar gradle/wrapper/gradle-wrapper.jar "$@"
else
  exec gradle "$@"
fi
