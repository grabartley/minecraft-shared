#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/../.." && pwd)"
watchdog="$root/.github/scripts/stall-watchdog.gradle"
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
	"$root/gradlew" -p "$work/$project" "$@" -I "$watchdog" >"$work/log" 2>&1
}

expect_stopped() {
	local name="$1" activity="$2"
	shift 2
	if build "$@"; then
		fail "$name is stopped"
	elif ! grep -q "::error::Gradle was stopped because it stalled: $activity for 1 seconds" "$work/log"; then
		fail "$name says why it was stopped"
	elif ! grep -A 20 '^"parked-thread" WAITING' "$work/log" | grep -q "CountDownLatch.await"; then
		fail "$name shows what its threads were waiting for"
	fi
}

mkdir -p "$work/stalled-configuration" "$work/stalled-task" "$work/broken" "$work/healthy"
cat >"$work/park.gradle" <<'GRADLE'
def parked = new Thread({ new java.util.concurrent.CountDownLatch(1).await() }, 'parked-thread')
parked.daemon = true
parked.start()
while (parked.state != Thread.State.WAITING) {
	Thread.onSpinWait()
}
GRADLE
echo "new java.util.concurrent.CountDownLatch(1).await()" >"$work/stalled-configuration/settings.gradle"
echo "" >"$work/stalled-task/settings.gradle"
cat >"$work/stalled-task/build.gradle" <<'GRADLE'
tasks.register('stalled') {
	doLast { new java.util.concurrent.CountDownLatch(1).await() }
}
GRADLE
cat >"$work/broken/settings.gradle" <<'GRADLE'
println "daemon: ${ProcessHandle.current().pid()}"
throw new GradleException('broken on purpose')
GRADLE
echo "" >"$work/healthy/settings.gradle"
cat >"$work/healthy/build.gradle" <<'GRADLE'
tasks.register('first') {
	doLast {}
}
tasks.register('second') {
	dependsOn 'first'
	def watchdog = gradle.sharedServices.registrations.getByName('stallWatchdog').service
	doLast {
		while (watchdog.get().activity != 'no task finished since :first') {
			Thread.onSpinWait()
		}
		println "daemon: ${ProcessHandle.current().pid()}"
		println "watchdogs: ${Thread.allStackTraces.keySet().count { it.name == 'stall-watchdog' }}"
	}
}
GRADLE

GRADLE_CONFIGURATION_LIMIT_SECONDS=1 expect_stopped "a stalled configuration" "it was still configuring the build" \
	stalled-configuration help -I "$work/park.gradle" --no-daemon

for flags in --no-configuration-cache --configuration-cache; do
	GRADLE_TASK_LIMIT_SECONDS=1 expect_stopped "a stalled task with $flags" "no task finished since the build was configured" \
		stalled-task stalled -I "$work/park.gradle" --no-daemon "$flags"
	if build broken help "$flags" || ! grep -q "broken on purpose" "$work/log"; then
		fail "a broken build keeps its own error with $flags"
	fi
	broken_daemon=$(grep "^daemon: " "$work/log")
	if ! build healthy second "$flags"; then
		fail "a healthy build passes with $flags"
	elif ! grep -qx "$broken_daemon" "$work/log"; then
		fail "both builds run in one daemon with $flags"
	elif ! grep -qx "watchdogs: 1" "$work/log"; then
		fail "only the running build has a watchdog with $flags"
	fi
done

if [ "$failures" -gt 0 ]; then
	echo "$failures failed"
	exit 1
fi
echo "Every stall watchdog check passed"
