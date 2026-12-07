#!/usr/bin/env bash
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
SCRIPT="$here/stage-release-assets.sh"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/src" "$tmp/dst"

printf 'normal' > "$tmp/src/sophisticatedbackpacks-26.2-3.26.22.jar"
printf 'debug' > "$tmp/src/sophisticatedbackpacks-26.2-3.26.22-debug.jar"
printf 'sources' > "$tmp/src/sophisticatedbackpacks-26.2-3.26.22-sources.jar"

bash "$SCRIPT" "$tmp/src" "$tmp/dst" sophisticatedbackpacks sophisticated-backpacks 26.2-3.26.22 7

check() {
	local src="$1" dst="$2"
	[ -f "$dst" ] || { echo "FAIL: missing $dst" >&2; exit 1; }
	cmp -s "$src" "$dst" || { echo "FAIL: wrong content in $dst" >&2; exit 1; }
}

check "$tmp/src/sophisticatedbackpacks-26.2-3.26.22.jar" "$tmp/dst/sophisticated-backpacks-v26.2-7.jar"
check "$tmp/src/sophisticatedbackpacks-26.2-3.26.22-debug.jar" "$tmp/dst/sophisticated-backpacks-v26.2-7-debug.jar"
check "$tmp/src/sophisticatedbackpacks-26.2-3.26.22-sources.jar" "$tmp/dst/sophisticated-backpacks-v26.2-7-sources.jar"

count=$(find "$tmp/dst" -type f | wc -l | tr -d ' ')
[ "$count" = 3 ] || { echo "FAIL: expected 3 assets, got $count" >&2; exit 1; }

for f in sophisticatedbackpacks-26.2-3.26.22.jar sophisticatedbackpacks-26.2-3.26.22-debug.jar sophisticatedbackpacks-26.2-3.26.22-sources.jar; do
	[ -f "$tmp/src/$f" ] || { echo "FAIL: source $f was modified" >&2; exit 1; }
done

echo "stage-release-assets tests passed"
