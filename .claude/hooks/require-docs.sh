#!/bin/bash
# PreToolUse hook (Claude Code): file edits in the project are blocked until a doc from docs/ for the task was read
# with the Read tool in this session. The index docs/README.md is imported by CLAUDE.md and does not count. Every
# subagent has its own marker (agent_id), so it reads the docs itself. A Kotlin file also needs code/quality.md: it is
# mandatory for any code edit. Anything unexpected lets the call through: the hook must never hang work.

input=$(cat)
tool=$(jq -r '.tool_name // empty' <<< "$input")
file=$(jq -r '.tool_input.file_path // .tool_input.notebook_path // empty' <<< "$input")
session=$(jq -r '(.session_id // "unknown") + "_" + (.agent_id // "main")' <<< "$input" | tr -c 'A-Za-z0-9_\n-' '_')
project="${CLAUDE_PROJECT_DIR:-$(pwd)}"

state_dir="${TMPDIR:-/tmp}/wallify-claude-docs"
marker="$state_dir/$session"

case "$tool" in
  Read)
    if [[ "$file" == "$project/docs/"*.md && "$file" != "$project/docs/README.md" ]]; then
      mkdir -p "$state_dir" && : > "$marker"
      [[ "$file" == "$project/docs/code/quality.md" ]] && : > "$marker.quality"
    fi
    exit 0
    ;;
  Write|Edit|MultiEdit|NotebookEdit)
    # Files outside the project (memory, scratchpad) are not project code.
    [[ "$file" != "$project/"* ]] && exit 0
    if [[ -e "$marker" && ( "$file" != *.kt || -e "$marker.quality" ) ]]; then exit 0; fi
    jq -n '{
      hookSpecificOutput: {
        hookEventName: "PreToolUse",
        permissionDecision: "deny",
        permissionDecisionReason: "STOP. Edit blocked: no doc for the task has been read in this session yet, or docs/code/quality.md, mandatory for every Kotlin edit, has not. The index docs/README.md is already in context (CLAUDE.md): find the rows for the task in \"What to read when\", read those docs with the Read tool, write the line \"Docs: <files>\" and repeat the edit. Do not work around the hook."
      }
    }'
    exit 0
    ;;
esac
exit 0