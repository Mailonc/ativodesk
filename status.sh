#!/usr/bin/env bash
set -u

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
RUNTIME_DIR="$ROOT_DIR/.runtime"

service_status() {
  local name="$1"
  local url="$2"
  local pid_file="$3"
  local expected_command="$4"
  local expected_cwd="$5"
  local pid=''
  local command=''
  local cwd=''
  local http_code='000'
  local ownership='não gerenciado por start.sh'

  if [[ -r "$pid_file" ]]; then
    IFS= read -r pid < "$pid_file" || pid=''
    if [[ "$pid" =~ ^[0-9]+$ ]]; then
      command="$(ps -ww -p "$pid" -o args= 2>/dev/null || true)"
      cwd="$(readlink -f "/proc/$pid/cwd" 2>/dev/null || true)"
      if [[ "$command" == *"$expected_command"* && "$cwd" == "$expected_cwd" ]]; then
        ownership="gerenciado (PID $pid)"
      fi
    fi
  fi

  http_code="$(curl --silent --output /dev/null --max-time 3 --write-out '%{http_code}' "$url" 2>/dev/null || true)"
  if [[ "$http_code" =~ ^2[0-9][0-9]$ ]]; then
    printf '%s: HTTP %s, %s (%s)\n' "$name" "$http_code" "$ownership" "$url"
  else
    printf '%s: indisponível (HTTP %s, %s)\n' "$name" "$http_code" "$url"
  fi
}

service_status 'Back-end' 'http://localhost:8080/api/dashboard' \
  "$RUNTIME_DIR/backend.pid" "$ROOT_DIR/backend/target/manutencao-computadores-api-1.0.0.jar" "$ROOT_DIR/backend"
service_status 'Front-end' 'http://localhost:4200/' \
  "$RUNTIME_DIR/frontend.pid" 'ng serve --host 127.0.0.1 --port 4200' "$ROOT_DIR/frontend"

if command -v ss >/dev/null 2>&1; then
  printf '\nPortas:\n'
  ss -ltn | awk 'NR == 1 || $4 ~ /:(4200|8080|11434)$/'
fi
