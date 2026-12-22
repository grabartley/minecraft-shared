#!/usr/bin/env bash
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/affected-modules.sh"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
failures=0

new_repo() {
	rm -rf "$work/repo"
	mkdir -p "$work/repo"
	cd "$work/repo"
	git init -q -b main
	git config user.email test@example.com
	git config user.name test
	cat >settings.gradle <<-'EOF'
		rootProject.name = 'fixture'

		include 'common', 'config'
		includeBuild 'build-logic'
		include "guns", ':gore'
		include('test-server')
		include 'gradle-plugin'
		include 'awareness', 'stealth'
		include 'test-support'
	EOF
	for module in common config guns gore test-server gradle-plugin awareness stealth test-support; do
		mkdir -p "$module/src/main/resources"
		echo "" >"$module/build.gradle"
	done
	for module in config guns gore test-server awareness stealth; do
		echo "{}" >"$module/src/main/resources/fabric.mod.json"
	done
	echo "implementation project(path: ':config', configuration: 'namedElements')" >awareness/build.gradle
	echo 'implementation project(":awareness")' >stealth/build.gradle
	echo "dependsOn project(':test-support').tasks.named('publish')" >gradle-plugin/build.gradle
	mkdir -p docs
	echo "" >build.gradle
	echo "" >README.md
	echo "" >docs/design.md
	git add -A
	git commit -qm base
}

expect() {
	local name="$1" expected="$2" actual
	shift 2
	git checkout -q -B change main
	for file in "$@"; do
		mkdir -p "$(dirname "$file")"
		echo "change" >>"$file"
	done
	git add -A
	git commit -qm change --allow-empty
	actual=$(GITHUB_OUTPUT= bash "$script" main change | tr '\n' ' ')
	if [ "$actual" != "$expected" ]; then
		echo "FAIL $name"
		echo "  expected: $expected"
		echo "  actual:   $actual"
		failures=$((failures + 1))
	else
		echo "ok   $name"
	fi
}

none='modules=[] root-format=false publish=false runtime=false plugin=false '
docs='modules=[] root-format=true publish=false runtime=false plugin=false '
everything='modules=["common","config","guns","gore","test-server","gradle-plugin","awareness","stealth","test-support"] root-format=false publish=true runtime=true plugin=true '

new_repo
expect "no change" "$none"
expect "docs only" "$docs" docs/design.md README.md
expect "repo metadata" "$none" .claude/settings.json .github/CODEOWNERS .github/FUNDING.yml LICENSE
expect "root .gitignore" "$none" .gitignore
expect "module .gitignore" 'modules=["guns"] root-format=false publish=true runtime=true plugin=false ' guns/.gitignore
expect "test mod gradle file" 'modules=["gradle-plugin"] root-format=true publish=true runtime=false plugin=true ' gradle-plugin/test-mod/build.gradle
expect "one runtime module" 'modules=["gore"] root-format=false publish=true runtime=true plugin=false ' gore/src/main/java/A.java
expect "library module" 'modules=["common"] root-format=false publish=true runtime=false plugin=false ' common/src/main/java/A.java
expect "two modules" 'modules=["common","guns"] root-format=false publish=true runtime=true plugin=false ' guns/a common/b
expect "test-server" 'modules=["test-server"] root-format=false publish=false runtime=true plugin=false ' test-server/src/main/A.java
expect "module readme" 'modules=["guns"] root-format=true publish=true runtime=true plugin=false ' guns/README.md
expect "checkstyle rules" "$everything" gradle-plugin/src/main/resources/com/grahambartley/shared/gradle/checkstyle.xml
expect "plugin module" 'modules=["gradle-plugin"] root-format=false publish=true runtime=false plugin=true ' gradle-plugin/test-mod/src/main/java/A.java
expect "a module and every module that depends on it" 'modules=["config","awareness","stealth"] root-format=false publish=true runtime=true plugin=false ' config/src/main/java/A.java
expect "a dependent module alone" 'modules=["stealth"] root-format=false publish=true runtime=true plugin=false ' stealth/src/main/java/A.java
expect "a dependent module and what depends on it" 'modules=["awareness","stealth"] root-format=false publish=true runtime=true plugin=false ' awareness/src/main/java/A.java
expect "a module the plugin depends on" 'modules=["gradle-plugin","test-support"] root-format=false publish=true runtime=false plugin=true ' test-support/src/main/java/A.java
expect "workflow" "$everything" .github/workflows/ci.yml
expect "unknown folder" "$everything" tools/a
expect "root gradle file" 'modules=["common","config","guns","gore","test-server","gradle-plugin","awareness","stealth","test-support"] root-format=true publish=true runtime=true plugin=true ' build.gradle

git checkout -q -B change main
git mv gore/build.gradle guns/moved.gradle
git commit -qm move
actual=$(GITHUB_OUTPUT= bash "$script" main change | tr '\n' ' ')
if [ "$actual" = 'modules=["guns","gore"] root-format=true publish=true runtime=true plugin=false ' ]; then
	echo "ok   move between modules"
else
	echo "FAIL move between modules: $actual"
	failures=$((failures + 1))
fi

actual=$(GITHUB_OUTPUT= bash "$script" --all | tr '\n' ' ')
if [ "$actual" = 'modules=["common","config","guns","gore","test-server","gradle-plugin","awareness","stealth","test-support"] root-format=true publish=true runtime=true plugin=true ' ]; then
	echo "ok   --all"
else
	echo "FAIL --all: $actual"
	failures=$((failures + 1))
fi

new_repo
mkdir -p orphan
echo "" >orphan/build.gradle.kts
if GITHUB_OUTPUT= bash "$script" --all >/dev/null 2>&1; then
	echo "FAIL a module missing from settings.gradle was not caught"
	failures=$((failures + 1))
else
	echo "ok   module missing from settings.gradle"
fi

new_repo
echo "rootProject.name = 'fixture'" >settings.gradle
rm -rf common config guns gore test-server gradle-plugin awareness stealth
if GITHUB_OUTPUT= bash "$script" --all >/dev/null 2>&1; then
	echo "FAIL an empty module list was not caught"
	failures=$((failures + 1))
else
	echo "ok   empty module list"
fi

if [ "$failures" -gt 0 ]; then
	echo "::error::$failures affected-modules case(s) failed."
	exit 1
fi
