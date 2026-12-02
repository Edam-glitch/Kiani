#!/usr/bin/env bash
# Launch Claude Code through OpenRouter's free-only model router.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
if [[ "$(git branch --show-current)" != "rescate/claude-code-kiani" ]]; then
  echo "Abre primero la rama rescate/claude-code-kiani." >&2
  exit 1
fi
if [[ -z "${OPENROUTER_API_KEY:-}" ]]; then
  read -rsp "Pega tu clave de OpenRouter (no se muestra): " OPENROUTER_API_KEY
  printf '\n'
fi
[[ -n "$OPENROUTER_API_KEY" ]] || { echo "Falta la clave." >&2; exit 1; }
if ! command -v claude >/dev/null 2>&1 && [[ ! -x "$HOME/.local/bin/claude" ]]; then
  installer="$(mktemp)"
  trap 'rm -f "$installer"' EXIT
  curl --fail --silent --show-error --location https://claude.ai/install.sh -o "$installer"
  bash "$installer"
  rm -f "$installer"
  trap - EXIT
fi
export PATH="$HOME/.local/bin:$PATH"
export ANTHROPIC_BASE_URL="https://openrouter.ai/api"
export ANTHROPIC_AUTH_TOKEN="$OPENROUTER_API_KEY"
export ANTHROPIC_API_KEY=""
unset OPENROUTER_API_KEY
export ANTHROPIC_MODEL="openrouter/free"
export ANTHROPIC_DEFAULT_FABLE_MODEL="$ANTHROPIC_MODEL"
export ANTHROPIC_DEFAULT_OPUS_MODEL="$ANTHROPIC_MODEL"
export ANTHROPIC_DEFAULT_SONNET_MODEL="$ANTHROPIC_MODEL"
export ANTHROPIC_DEFAULT_HAIKU_MODEL="$ANTHROPIC_MODEL"
export CLAUDE_CODE_SUBAGENT_MODEL="$ANTHROPIC_MODEL"
export CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC=1
unset CLAUDE_CODE_EXPERIMENTAL_AGENT_TEAMS
claude --version
printf '%s\n' "Ruta gratuita: openrouter/free. Comprueba /status y el panel de actividad de OpenRouter. No cambies a modelos de pago."
exec claude --model openrouter/free
