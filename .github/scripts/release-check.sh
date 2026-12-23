#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/../.."

MODULES=$(./gradlew -q publishedModules)
./gradlew -p .github/release-check resolveLibrary \
  -PmavenUrl="file://$PWD/build/release-repository" \
  -PlibraryVersion="$(.github/scripts/publish-for-check.sh --version)" \
  -Pmodules="$MODULES"
