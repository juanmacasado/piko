#!/usr/bin/env bash
# Fork-only, used by sync-upstream.yml: prints the commit of the forked Piko Patches Library that
# matches the version Piko asks for in gradle/libs.versions.toml.
#
#   select_library.sh <clone of the library fork> <branch ref> <required version>
#
# It is the newest commit of the branch with that version or, when the branch skipped it, the
# branch itself if its version is higher. Exits with 2 when the branch is still behind.
set -euo pipefail
library="$1" ref="$2" required="$3"

version_at() { git -C "$library" show "$1:gradle.properties" | sed -n 's/^version *= *//p' | tr -d '[:space:]'; }

while read -r commit; do
  if [ "$(version_at "$commit")" = "$required" ]; then
    echo "$commit"
    exit 0
  fi
done < <(git -C "$library" rev-list --first-parent --max-count=60 "$ref")

current="$(version_at "$ref")"
# sort -V puts "~" before the end of the string, so 1.0.0-dev.1 comes before 1.0.0.
newest="$(printf '%s\n%s\n' "${current//-/\~}" "${required//-/\~}" | sort -V | tail -n 1)"
if [ "$newest" = "${current//-/\~}" ]; then
  git -C "$library" rev-parse "$ref"
  exit 0
fi
echo "The library fork is at $current, but Piko needs $required" >&2
exit 2
