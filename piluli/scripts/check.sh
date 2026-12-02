#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

mise exec -- ./gradlew \
  :app:testDebugUnitTest \
  :app:lintDebug \
  :app:assembleDebug \
  :app:assembleRelease \
  --console=plain
