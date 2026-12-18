#!/usr/bin/env bash
set -euo pipefail

cd "$(git rev-parse --show-toplevel)"

modules=$(sed -n "s/^include '\([^']*\)'.*/\1/p" settings.gradle)
affected=""
all=false
root_format=false

is_module() {
	printf '%s\n' "$modules" | grep -qxF "$1"
}

if [ "${1:-}" = "--all" ]; then
	all=true
	root_format=true
else
	changed=$(git diff --name-only --no-renames "${1:?base commit}" "${2:?head commit}")

	while IFS= read -r file; do
		[ -n "$file" ] || continue

		case "$file" in
		*.gradle | *.md | .gitignore | */.gitignore) root_format=true ;;
		esac

		case "$file" in
		docs/* | README.md | LICENSE | .gitignore | .claude/* | .github/CODEOWNERS | .github/FUNDING.yml) continue ;;
		config/checkstyle/*)
			all=true
			continue
			;;
		esac

		module="${file%%/*}"
		if [ "$module" != "$file" ] && is_module "$module"; then
			affected="$affected $module "
		else
			all=true
		fi
	done <<<"$changed"
fi

selected=""
publish=false
runtime=false
for module in $modules; do
	if [ "$all" != true ] && [[ "$affected" != *" $module "* ]]; then
		continue
	fi
	selected="$selected\"$module\","
	if [ "$module" = "test-server" ]; then
		runtime=true
	else
		publish=true
		if [ -f "$module/src/main/resources/fabric.mod.json" ]; then
			runtime=true
		fi
	fi
done

{
	echo "modules=[${selected%,}]"
	echo "root-format=$root_format"
	echo "publish=$publish"
	echo "runtime=$runtime"
} >>"${GITHUB_OUTPUT:-/dev/stdout}"
