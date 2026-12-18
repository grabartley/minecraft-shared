#!/usr/bin/env bash
set -euo pipefail

report="${1:-test-server/build/gametest-results.xml}"

if [[ ! -f "$report" ]]; then
  echo "No gametest report at $report."
  exit 0
fi

decode() {
  sed -e 's/&quot;/"/g' -e "s/&apos;/'/g" -e 's/&lt;/</g' -e 's/&gt;/>/g' -e 's/&amp;/\&/g' -e 's/%/%25/g'
}

printed=0
while IFS= read -r line; do
  name=$(sed -E 's/.* name="([^"]*)".*/\1/' <<<"$line")
  tag=$(sed -E 's/.*<(failure|skipped).*/\1/' <<<"$line")
  message=$(sed -E 's/.*<(failure|skipped) message="([^"]*)".*/\2/' <<<"$line" | decode)
  if [[ "$tag" == "failure" ]]; then
    echo "::error title=Gametest failed::$name: $message"
  else
    echo "::warning title=Optional gametest failed::$name: $message"
  fi
  printed=$((printed + 1))
done < <(tr -d '\n' <"$report" | grep -oE '<testcase [^>]*>[[:space:]]*<(failure|skipped) message="[^"]*"' || true)

if [[ "$printed" -eq 0 ]]; then
  echo "No failed gametests in $report."
fi
