#!/usr/bin/env bash
# Checks the tracked files against the text rules: no em or en dash, no typographic quotes or
# ellipsis in code and config, no TODO without an issue number, no section-marker or
# change-narration comments.
set -u

cd "$(git rev-parse --show-toplevel)"

mapfile -t tracked < <(git -c core.quotePath=false ls-files | grep -vE '\.(jar|png|gif)$|^gradlew(\.bat)?$')
mapfile -t code < <(printf '%s\n' "${tracked[@]}" | grep -E '\.(java|kt|kts)$')
mapfile -t config < <(printf '%s\n' "${tracked[@]}" | grep -E '\.(java|kt|kts|yml|yaml|json|toml|properties)$')

dashes=$'\xe2\x80\x93\|\xe2\x80\x94'
typography=$'\xe2\x80\x9c\|\xe2\x80\x9d\|\xe2\x80\x98\|\xe2\x80\x99\|\xe2\x80\xa6'
failed=0

report() {
  if [ -n "$2" ]; then
    printf '%s:\n%s\n' "$1" "$2"
    failed=1
  fi
}

report "Em or en dash in a file" "$(grep -nIH "$dashes" "${tracked[@]}")"
report "Em or en dash in a file name" "$(printf '%s\n' "${tracked[@]}" | grep "$dashes")"
report "Typographic quote or ellipsis in code or config" "$(grep -nIH "$typography" "${config[@]}")"
report "TODO without an issue number" "$(grep -nEH '//\s*(TODO|FIXME|XXX)\b' "${code[@]}" | grep -vE '\(#[0-9]+\)')"
report "Section marker comment" "$(grep -nEH '//\s*-{3,}|//\s*={3,}|/\*\s*-{3,}' "${code[@]}")"
report "Comment narrating a change" "$(grep -niEH '//.*\b(added|removed|changed|fixed|refactored|moved) (for|in|by|to fix)\b' "${code[@]}")"

exit "$failed"
