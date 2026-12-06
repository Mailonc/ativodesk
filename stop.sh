#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
RUNTIME_DIR="$ROOT_DIR/.runtime"

process_command() {
  ps -ww -p "$1" -o args= 2>/dev/null || true
}

stop_tree() {
  local pid="$1"
  local expected_command="$2"
  local expected_cwd="${3:-}"
  local command
  local cwd
  local child_pid
  local attempt

  command="$(process_command "$pid")"
  [[ -n "$command" && "$command" == *"$expected_command"* ]] || return 1
  if [[ -n "$expected_cwd" ]]; then
    cwd="$(readlink -f "/proc/$pid/cwd" 2>/dev/null || true)"
    [[ "$cwd" == "$expected_cwd" ]] || return 1
  fi

  while IFS= read -r child_pid; do
    [[ "$child_pid" =~ ^[0-9]+$ ]] || continue
    command="$(process_command "$child_pid")"
    if [[ "$command" == *"$ROOT_DIR/"* ]]; then
      stop_tree "$child_pid" "$ROOT_DIR/" || true
    fi
  done < <(ps -o pid= --ppid "$pid" 2>/dev/null || true)

  kill -TERM "$pid" 2>/dev/null || return 0
  for attempt in {1..10}; do
    kill -0 "$pid" 2>/dev/null || return 0
    sleep 0.5
  done
  kill -KILL "$pid" 2>/dev/null || true
}

stop_service() {
  local name="$1"
  local pid_file="$2"
  local expected_command="$3"
  local expected_cwd="$4"
  local pid
  local command

  if [[ ! -r "$pid_file" ]]; then
    printf '%s: nenhum PID gerenciado.\n' "$name"
    return 0
  fi
  IFS= read -r pid < "$pid_file" || pid=''
  if [[ ! "$pid" =~ ^[0-9]+$ ]]; then
    printf '%s: PID inválido; não foi encerrado nenhum processo.\n' "$name" >&2
    return 1
  fi
  command="$(process_command "$pid")"
  local cwd
  cwd="$(readlink -f "/proc/$pid/cwd" 2>/dev/null || true)"
  if [[ -z "$command" ]]; then
    rm -f -- "$pid_file"
    printf '%s: processo já encerrado; PID obsoleto removido.\n' "$name"
    return 0
  fi
  if [[ "$command" != *"$expected_command"* || "$cwd" != "$expected_cwd" ]]; then
    printf '%s: PID %s não corresponde ao comando deste projeto; não foi encerrado.\n' "$name" "$pid" >&2
    return 1
  fi

  stop_tree "$pid" "$expected_command" "$expected_cwd"
  rm -f -- "$pid_file"
  printf '%s: processo do projeto encerrado.\n' "$name"
}

status=0
stop_service 'Front-end' "$RUNTIME_DIR/frontend.pid" 'ng serve --host 127.0.0.1 --port 4200' "$ROOT_DIR/frontend" || status=1
stop_service 'Back-end' "$RUNTIME_DIR/backend.pid" "$ROOT_DIR/backend/target/manutencao-computadores-api-1.0.0.jar" "$ROOT_DIR/backend" || status=1
exit "$status"
