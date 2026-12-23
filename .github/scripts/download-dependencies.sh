#!/usr/bin/env bash
set -euo pipefail

scripts="$(cd "$(dirname "$0")" && pwd)"

for project_dir in "$@"; do
	./gradlew -p "$project_dir" resolveDependencies --no-configuration-cache -I "$scripts/resolve-dependencies.gradle"
done
