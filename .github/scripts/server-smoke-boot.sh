#!/usr/bin/env bash
set -euo pipefail

if (( $# < 4 )); then
  echo "Usage: $0 <project dir> <gradle task> <run dir> <mod id>..." >&2
  exit 2
fi

PROJECT_DIR="$1"
TASK="$2"
RUN_DIR="$3"
shift 3
MOD_IDS=("$@")
BOOT_TIMEOUT="${BOOT_TIMEOUT:-300}"
STOP_TIMEOUT="${STOP_TIMEOUT:-60}"
SETTLE_SECONDS="${SETTLE_SECONDS:-10}"
FAILURE_PATTERN='Crash Report|Exception in thread|Encountered an unexpected exception|^[[:space:]]+at [A-Za-z0-9_.$]+\('
FIFO="$(mktemp -u)"
OUT_FIFO="$(mktemp -u)"
SERVER_PID=
TEE_PID=

kill_tree() {
  local child
  for child in $(pgrep -P "$1" 2>/dev/null); do
    kill_tree "$child"
  done
  kill "$1" 2>/dev/null || true
}

show_threads() {
  local child
  echo "Threads of process $1, $(ps -o comm= -p "$1"):"
  "${JAVA_HOME:+$JAVA_HOME/bin/}jstack" "$1" 2>&1 || true
  for child in $(pgrep -P "$1" 2>/dev/null); do
    show_threads "$child"
  done
}

cleanup() {
  if [[ -n "$SERVER_PID" ]] && kill -0 "$SERVER_PID" 2>/dev/null; then
    kill_tree "$SERVER_PID"
  fi
  if [[ -n "$TEE_PID" ]]; then
    kill "$TEE_PID" 2>/dev/null || true
  fi
  rm -f "$FIFO" "$OUT_FIFO"
}
trap cleanup EXIT

drain_log() {
  local deadline=$((SECONDS + STOP_TIMEOUT))
  while kill -0 "$TEE_PID" 2>/dev/null; do
    if (( SECONDS >= deadline )); then
      echo "::error::Server output was still open ${STOP_TIMEOUT}s after the server exited"
      exit 1
    fi
    sleep 1
  done
  TEE_PID=
}

rm -rf "$RUN_DIR"
mkdir -p "$RUN_DIR"
LOG="$RUN_DIR/smoke.log"
echo "eula=true" > "$RUN_DIR/eula.txt"
touch "$RUN_DIR/server.properties"

mkfifo "$FIFO" "$OUT_FIFO"
tee "$LOG" < "$OUT_FIFO" &
TEE_PID=$!
./gradlew -p "$PROJECT_DIR" "$TASK" --no-daemon --stacktrace < "$FIFO" > "$OUT_FIFO" 2>&1 &
SERVER_PID=$!
exec 3> "$FIFO"

deadline=$((SECONDS + BOOT_TIMEOUT))
until grep -q 'Done (' "$LOG"; do
  if ! kill -0 "$SERVER_PID" 2>/dev/null; then
    drain_log
    if grep -q 'Done (' "$LOG"; then
      echo "::error::Server exited on its own right after reaching Done"
    else
      echo "::error::Server exited before reaching Done"
    fi
    exit 1
  fi
  if (( SECONDS >= deadline )); then
    echo "::error::Server did not reach Done within ${BOOT_TIMEOUT}s. The thread dumps below show what it was waiting for."
    show_threads "$SERVER_PID"
    exit 1
  fi
  sleep 1
done

sleep "$SETTLE_SECONDS"
if ! kill -0 "$SERVER_PID" 2>/dev/null; then
  drain_log
  echo "::error::Server exited on its own right after reaching Done"
  exit 1
fi

echo "stop" >&3
exec 3>&-

deadline=$((SECONDS + STOP_TIMEOUT))
while kill -0 "$SERVER_PID" 2>/dev/null; do
  if (( SECONDS >= deadline )); then
    echo "::error::Server did not exit within ${STOP_TIMEOUT}s after stop. The thread dumps below show what it was waiting for."
    show_threads "$SERVER_PID"
    exit 1
  fi
  sleep 1
done

status=0
wait "$SERVER_PID" || status=$?
if (( status != 0 )); then
  echo "::error::Server exited with status ${status} after stop"
  exit "$status"
fi

drain_log

if ! grep -qF 'All dimensions are saved' "$LOG"; then
  echo "::error::Server log is missing 'All dimensions are saved'"
  exit 1
fi

for mod_id in "${MOD_IDS[@]}"; do
  if ! grep -qE "^[[:space:]]+- ${mod_id} " "$LOG"; then
    echo "::error::Mod ${mod_id} did not load on the server"
    exit 1
  fi
done

if grep -E "$FAILURE_PATTERN" "$LOG"; then
  echo "::error::Server log shows an error or crash"
  exit 1
fi

echo "Server reached Done with every mod loaded, ticked for ${SETTLE_SECONDS}s, and stopped cleanly"
