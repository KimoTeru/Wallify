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
    # The shared event "back" belongs to no screen and keeps its prefix.
    [[ "$line" == *BaseContract.UiEvent.* ]] && continue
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
      check '^[^*/]*[A-Za-z0-9_)>]!!' 'no !!: handle null (code/code-style.md § Plain code)'
      check '^[[:space:]]*(private |internal )?va[lr] [a-wz]( |:|$)' 'a one-letter name says nothing, only x and y stay (code/code-style.md § Names)'
      check 'catch \(e: ' 'a caught error is called error (code/code-style.md § Names)'
      check '^[[:space:]]*private val _[a-zA-Z]+ = Mutable' 'field instead of the pair _state / state (code/code-style.md § Coroutines and threads)'
      check '^[^*]*class [A-Za-z]+UseCase\b' 'no use cases, joining belongs to XxxScreenRepository (architecture/layers.md § Repository of a screen)'
      if [[ "$relative" != */ui/modifier/* ]]; then
        check '^[^*]*\.then\(' 'applyIf / applyIfNotNull instead of .then (code/code-style.md § Project style and ready utilities)'
      fi
      while IFS=$'\t' read -r number message; do
        [[ -n "$number" ]] && problems+=("$relative:$number — $message")
      done < <(perl "$(dirname "${BASH_SOURCE[0]}")/check-shape.pl" "$file" "$head_file" 2>/dev/null)
    fi
    if [[ "$relative" == */src/*ain/* && ( "$relative" == feature/* || "$relative" == core/presentation/* ) ]]; then
      check '^[^*]*(^|[^A-Za-z])(Main|Root|[A-Z][A-Za-z]*)Contract\.UiEvent\.[A-Z]' 'UiEvent.Xxx for the own event, import … as MainUiEvent for another screen (code/presentation.md § Rules, item 4)'
    fi
    if [[ "$relative" == feature/*/src/*ain/* ]]; then
      check '^import org\.kimoteru\.wallify\.core\.(data|network|database|datastore|storage)\.' 'a feature sees only core:domain (architecture/layers.md § Rules of the layers)'
      if [[ "$relative" == */presentation/* ]]; then
        check '^import org\.kimoteru\.wallify\.core\.domain\.(repository|usecase)\.' 'a Logic takes data only from XxxScreenRepository (architecture/layers.md § Repository of a screen)'
      fi
      if [[ "$relative" == */presentation/ui/*Ui.kt && "$relative" != */ui/utils/* ]]; then
        check '^(private|internal) .*(fun|val|class|object) ' 'only the contract, the preview and the screen here, the rest in ui/utils (code/presentation.md § Shape of a screen)'
      fi
    fi
    check '^import .*\.\*$' 'no star imports (code/code-style.md § Formatting)'
    check 'override fun onCreate\(\) = ' 'write onCreate() out in full: coroutineScope.launch { launch { … } } (code/presentation.md, item 8)'
    if [[ "$relative" == feature/* ]]; then
      check 'Color\(0x' 'colors only from AppTheme (design/foundations.md)'
      check 'TextStyle\(' 'fonts only from AppTheme.typography (design/foundations.md)'
      check '[^A-Za-z0-9_.][0-9]+(\.[0-9]+)?\.(dp|sp)\b' 'sizes only from AppTheme (design/foundations.md)'
      check 'class Default[A-Z][A-Za-z]*Component\b' 'the name of the screen goes first: XxxDefaultComponent (code/code-style.md § Names)'
      check '^[[:space:]]*data (class|object) On[A-Z]' 'an event is a command: ShowFilters, not OnFiltersClick (code/code-style.md § Names)'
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