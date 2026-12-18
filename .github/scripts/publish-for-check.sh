#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/../.."

VERSION="0.0.0-check+$(sed -n 's/^minecraft_version=//p' gradle.properties)"

if [ "${1:-}" = "--version" ]; then
  echo "$VERSION"
  exit 0
fi

TASK=publishAllPublicationsToReleaseRepository
if [ -n "${1:-}" ]; then
  TASK=":$1:$TASK"
fi

./gradlew "$TASK" -Pversion="$VERSION" --build-cache
