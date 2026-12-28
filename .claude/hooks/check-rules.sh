#!/bin/bash
# PostToolUse hook (Claude Code): after an edit checks the file against the rules of CLAUDE.md and docs/ that a
# script can see. Only lines that are new against HEAD are reported, so old code does not get in the way. Violations
# go back to the model (exit 2), which fixes them in the same turn. Anything unexpected passes silently.

input=$(cat)
file=$(jq -r '.tool_input.file_path // .tool_response.filePath // empty' <<< "$input")
project="${CLAUDE_PROJECT_DIR:-$(pwd)}"

[[ -z "$file" || ! -f "$file" || "$file" != "$project/"* ]] && exit 0
[[ "$file" == */build/* || "$file" == */.gradle/* || "$file" == */.git/* ]] && exit 0

relative="${file#"$project"/}"
head_file=$(mktemp)
trap 'rm -f "$head_file"' EXIT
git -C "$project" show "HEAD:$relative" > "$head_file" 2>/dev/null || : > "$head_file"

problems=()

# Reports every line matching the regex that is not in the HEAD version of the file.
check() {
  local regex="$1" message="$2"
  while IFS=: read -r number line; do
    [[ -z "$number" ]] && continue
    grep -Fxq -- "$line" "$head_file" && continue
    problems+=("$relative:$number — $message")
  done < <(grep -nE -- "$regex" "$file")
}

if [[ "$(tail -c1 "$file" | xxd -p)" == "0a" ]]; then
  problems+=("$relative — the file ends with a newline; remove it (code/code-style.md § Formatting)")
fi

case "$relative" in
  *.kt)
    if [[ "$relative" == */commonMain/* ]]; then
      check '^import (android|java|javax)\.' 'only multiplatform APIs in commonMain (architecture/overview.md § Platforms)'
    fi
    if [[ "$relative" != */dispatcher/AppDispatchers.kt ]]; then
      check 'Dispatchers\.(IO|Main|Default|Unconfined)' 'AppDispatchers instead of Dispatchers.* (code/code-style.md § Coroutines and threads)'
    fi
    check 'System\.currentTimeMillis' 'TimeProvider or kotlin.time.Clock (code/code-style.md § Time)'
    if [[ "$relative" == */src/*ain/* ]]; then
      check '^((private|internal|public|lateinit) )*var ' 'no global var: state lives in a class instance (code/quality.md § Readable and testable code)'
      check '^[[:space:]]*if \(.*\) return(@[A-Za-z]+)?$' 'no bare exit: a named condition around the action (code/quality.md § Explicit conditions)'
    fi
    check '^import .*\.\*$' 'no star imports (code/code-style.md § Formatting)'
    check 'override fun onCreate\(\) = ' 'write onCreate() out in full: coroutineScope.launch { launch { … } } (code/presentation.md, item 8)'
    if [[ "$relative" == feature/* ]]; then
      check 'Color\(0x' 'colors only from AppTheme (design/foundations.md)'
      check 'TextStyle\(' 'fonts only from AppTheme.typography (design/foundations.md)'
      check '[^A-Za-z0-9_.][0-9]+(\.[0-9]+)?\.(dp|sp)\b' 'sizes only from AppTheme (design/foundations.md)'
      check 'instanceKeeper\.getOrCreate' 'retainedLogic { … } creates the logic (code/presentation.md)'
    fi
    while read -r number; do
      line=$(sed -n "${number}p" "$file")
      grep -Fxq -- "$line" "$head_file" && continue
      problems+=("$relative:$number — line longer than 120 characters (code/code-style.md § Formatting)")
    done < <(perl -CSD -ne 'chomp; print "$.\n" if length($_) > 120' "$file")
    ;;
  */build.gradle.kts)
    check 'repositories[[:space:]]*\{' 'repositories {} in modules is forbidden (setup/gradle-conventions.md)'
    ;;
esac

[[ ${#problems[@]} -eq 0 ]] && exit 0

{
  echo "Project rules are violated, fix them in the same turn:"
  printf -- '- %s\n' "${problems[@]}"
} >&2
exit 2