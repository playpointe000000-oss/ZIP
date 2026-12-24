#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
bash tools/init.sh
if [ -x ./gradlew ]; then ./gradlew clean assembleRelease
else gradle clean assembleRelease; fi
ls -lh app/build/outputs/apk/release/app-release.apk
