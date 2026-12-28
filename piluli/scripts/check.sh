#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

mise exec -- ./gradlew \
  :app:testGithubDebugUnitTest :app:testRustoreDebugUnitTest \
  :app:lintGithubDebug :app:lintRustoreDebug \
  :app:assembleGithubDebug :app:assembleRustoreDebug \
  :app:assembleGithubRelease :app:assembleRustoreRelease \
  --console=plain

python3 scripts/check-distribution.py
