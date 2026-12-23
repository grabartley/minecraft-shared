#!/usr/bin/env bash
set -euo pipefail

scripts="$(cd "$(dirname "$0")" && pwd)"
cd "$(git rev-parse --show-toplevel)"

{
	git ls-files --stage -- '*.gradle' '*.gradle.kts' '*gradle.properties' '*gradle-wrapper.properties' '*.versions.toml' 'gradle-plugin/src/main/java'
	git hash-object "$scripts/resolve-dependencies.gradle"
} | git hash-object --stdin | sed "s/^/gradle-dependencies-$(uname -s)-/"
