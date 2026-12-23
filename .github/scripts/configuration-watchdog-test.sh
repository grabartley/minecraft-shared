#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/../.." && pwd)"
watchdog="$root/.github/scripts/configuration-watchdog.gradle"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
failures=0

fail() {
	echo "FAIL $1"
	cat "$work/log"
	failures=$((failures + 1))
}

build() {
	local project="$1"
	shift
	"$root/gradlew" -p "$work/$project" -I "$watchdog" "$@" >"$work/log" 2>&1
}

mkdir -p "$work/stalled" "$work/broken" "$work/healthy"
echo "new java.util.concurrent.CountDownLatch(1).await()" >"$work/stalled/settings.gradle"
echo "throw new GradleException('broken on purpose')" >"$work/broken/settings.gradle"
echo "" >"$work/healthy/settings.gradle"
cat >"$work/healthy/build.gradle" <<'GRADLE'
tasks.register('countWatchdogs') {
	doLast {
		println "watchdogs: ${Thread.allStackTraces.keySet().count { it.name == 'configuration-watchdog' }}"
	}
}
GRADLE

if GRADLE_CONFIGURATION_LIMIT_SECONDS=1 build stalled help --no-daemon; then
	fail "a stalled configuration is stopped"
elif ! grep -q "::error::Gradle was still configuring the build after 1 seconds" "$work/log"; then
	fail "a stalled configuration says why it was stopped"
elif ! grep -q "CountDownLatch.await" "$work/log"; then
	fail "a stalled configuration shows what it was waiting for"
fi

for flags in --no-configuration-cache --configuration-cache; do
	if build broken help "$flags" || ! grep -q "broken on purpose" "$work/log"; then
		fail "a broken build keeps its own error with $flags"
	fi
	if ! build healthy countWatchdogs "$flags" || ! grep -q "^watchdogs: 0$" "$work/log"; then
		fail "no watchdog is left once a build is configured with $flags"
	fi
done

if [ "$failures" -gt 0 ]; then
	echo "$failures failed"
	exit 1
fi
echo "Every configuration watchdog check passed"
