#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
RUNTIME_DIR="$ROOT_DIR/.runtime"
LOG_DIR="$RUNTIME_DIR/logs"
BACKEND_PID_FILE="$RUNTIME_DIR/backend.pid"
FRONTEND_PID_FILE="$RUNTIME_DIR/frontend.pid"
BACKEND_JAR="$ROOT_DIR/backend/target/manutencao-computadores-api-1.0.0.jar"
FRONTEND_PROCESS_MARKER='ng serve --host 127.0.0.1 --port 4200'

mkdir -p "$LOG_DIR"

fail() {
  printf 'Erro: %s\n' "$1" >&2
  exit 1
}

port_is_listening() {
  ss -H -ltn "sport = :$1" 2>/dev/null | grep -q .
}

managed_process_running() {
  local pid_file="$1"
  local expected_command="$2"
  local expected_cwd="$3"
  local pid
  local command
  local cwd

  [[ -r "$pid_file" ]] || return 1
  IFS= read -r pid < "$pid_file" || return 1
  [[ "$pid" =~ ^[0-9]+$ ]] || return 1
  kill -0 "$pid" 2>/dev/null || return 1
  command="$(ps -ww -p "$pid" -o args= 2>/dev/null || true)"
  cwd="$(readlink -f "/proc/$pid/cwd" 2>/dev/null || true)"
  [[ "$command" == *"$expected_command"* && "$cwd" == "$expected_cwd" ]]
}

clear_stale_pid_file() {
  local pid_file="$1"
  local pid

  [[ -f "$pid_file" ]] || return 0
  IFS= read -r pid < "$pid_file" || pid=''
  [[ "$pid" =~ ^[0-9]+$ ]] || fail "PID inválido em $pid_file; revise o arquivo antes de continuar."
  if kill -0 "$pid" 2>/dev/null; then
    fail "O PID $pid está ativo, mas não corresponde ao comando esperado. Nada foi encerrado."
  fi
  rm -f -- "$pid_file"
}

start_backend() {
  if managed_process_running "$BACKEND_PID_FILE" "$BACKEND_JAR" "$ROOT_DIR/backend"; then
    printf 'Back-end já iniciado por este projeto.\n'
    return
  fi
  clear_stale_pid_file "$BACKEND_PID_FILE"
  port_is_listening 8080 && fail 'A porta 8080 já está ocupada por um processo não gerenciado; nada foi encerrado.'

  if ! command -v mvn >/dev/null 2>&1; then
    fail 'Maven não foi encontrado no PATH.'
  fi
  if ! command -v java >/dev/null 2>&1; then
    fail 'Java não foi encontrado no PATH.'
  fi
  if ! (cd "$ROOT_DIR/backend" && mvn -DskipTests package) >"$LOG_DIR/backend-build.log" 2>&1; then
    tail -n 50 "$LOG_DIR/backend-build.log" >&2
    fail 'A compilação do back-end falhou; consulte .runtime/logs/backend-build.log.'
  fi
  [[ -f "$BACKEND_JAR" ]] || fail "Artefato não encontrado: $BACKEND_JAR"

  (
    cd "$ROOT_DIR/backend"
    nohup env SERVER_ADDRESS=127.0.0.1 java -jar "$BACKEND_JAR" >>"$LOG_DIR/backend.log" 2>&1 </dev/null &
    printf '%s\n' "$!" > "$BACKEND_PID_FILE"
  )
  printf 'Back-end iniciado; aguardando http://localhost:8080/api/dashboard\n'
  local attempt
  for attempt in {1..60}; do
    if curl --fail --silent --max-time 2 http://localhost:8080/api/dashboard >/dev/null; then
      return
    fi
    sleep 1
  done
  tail -n 50 "$LOG_DIR/backend.log" >&2 || true
  fail 'O back-end não respondeu; consulte .runtime/logs/backend.log.'
}

start_frontend() {
  if managed_process_running "$FRONTEND_PID_FILE" "$FRONTEND_PROCESS_MARKER" "$ROOT_DIR/frontend"; then
    printf 'Front-end já iniciado por este projeto.\n'
    return
  fi
  clear_stale_pid_file "$FRONTEND_PID_FILE"
  port_is_listening 4200 && fail 'A porta 4200 já está ocupada por um processo não gerenciado; nada foi encerrado.'
  [[ -f "$ROOT_DIR/frontend/node_modules/@angular/cli/bin/ng.js" ]] || fail 'Dependências Angular não encontradas; execute npm ci em frontend/.'

  (
    cd "$ROOT_DIR/frontend"
    nohup node "$ROOT_DIR/frontend/node_modules/@angular/cli/bin/ng.js" serve --host 127.0.0.1 --port 4200 >>"$LOG_DIR/frontend.log" 2>&1 </dev/null &
    printf '%s\n' "$!" > "$FRONTEND_PID_FILE"
  )
  printf 'Front-end iniciado; aguardando http://localhost:4200\n'
  local attempt
  for attempt in {1..60}; do
    if curl --fail --silent --max-time 2 http://localhost:4200/ >/dev/null; then
      return
    fi
    sleep 1
  done
  tail -n 50 "$LOG_DIR/frontend.log" >&2 || true
  fail 'O front-end não respondeu; consulte .runtime/logs/frontend.log.'
}

start_backend
start_frontend
printf 'AtivoDesk disponível em http://localhost:4200 (API: http://localhost:8080/api)\n'
