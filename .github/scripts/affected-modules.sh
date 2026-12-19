#!/usr/bin/env bash
set -euo pipefail

cd "$(git rev-parse --show-toplevel)"

modules=$(grep -E "^\s*include[[:space:](]" settings.gradle | grep -oE "['\"][^'\"]+['\"]" | tr -d "'\"" | sed "s/^://")

is_module() {
	case $'\n'"$modules"$'\n' in
	*$'\n'"$1"$'\n'*) return 0 ;;
	*) return 1 ;;
	esac
}

if [ -z "$modules" ]; then
	echo "::error::No modules found in settings.gradle." >&2
	exit 1
fi

for build_file in */build.gradle */build.gradle.kts; do
	[ -e "$build_file" ] || continue
	folder="${build_file%%/*}"
	if ! is_module "$folder"; then
		echo "::error::$folder has a build.gradle but is not included in settings.gradle." >&2
		exit 1
	fi
done

affected=""
all=false
root_format=false

if [ "${1:-}" = "--all" ]; then
	all=true
	root_format=true
else
	changed=$(git diff --name-only --no-renames "${1:?base commit}" "${2:?head commit}")

	while IFS= read -r file; do
		[ -n "$file" ] || continue

		case "$file" in
		*.gradle | *.md) root_format=true ;;
		esac

		case "$file" in
		docs/* | README.md | LICENSE | .gitignore | .claude/* | .github/CODEOWNERS | .github/FUNDING.yml) continue ;;
		gradle-plugin/src/main/resources/com/grahambartley/shared/gradle/checkstyle.xml)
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

dependencies_of() {
	local file dependency
	for file in "$1/build.gradle" "$1/build.gradle.kts"; do
		[ -f "$file" ] || continue
		for dependency in $(grep -oE "project\((path:[[:space:]]*)?['\"]:[^'\"]+['\"]" "$file" | grep -oE "['\"]:[^'\"]+['\"]" | tr -d "'\"" | sed "s/^://" || true); do
			if is_module "$dependency"; then
				echo "$dependency"
			fi
		done
	done
}

if [ "$all" != true ]; then
	grew=true
	while [ "$grew" = true ]; do
		grew=false
		for module in $modules; do
			[[ "$affected" == *" $module "* ]] && continue
			for dependency in $(dependencies_of "$module"); do
				if [[ "$affected" == *" $dependency "* ]]; then
					affected="$affected $module "
					grew=true
					break
				fi
			done
		done
	done
fi

selected=""
publish=false
runtime=false
plugin=false
for module in $modules; do
	if [ "$all" != true ] && [[ "$affected" != *" $module "* ]]; then
		continue
	fi
	selected="$selected\"$module\","
	if [ "$module" = "test-server" ]; then
		runtime=true
	else
		publish=true
		if [ "$module" = "gradle-plugin" ]; then
			plugin=true
		fi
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
	echo "plugin=$plugin"
} >>"${GITHUB_OUTPUT:-/dev/stdout}"
