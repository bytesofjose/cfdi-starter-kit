#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

DETACH="-d"
if [[ "${1:-}" == "--foreground" ]]; then
  DETACH=""
fi

command -v docker >/dev/null 2>&1 || { echo "Docker no encontrado. Instálalo y vuelve a intentar." >&2; exit 1; }
docker compose version >/dev/null 2>&1 || { echo "docker compose no disponible (plugin requerido)." >&2; exit 1; }
command -v curl >/dev/null 2>&1 || { echo "curl no encontrado (requerido para verificar la salud de los servicios)." >&2; exit 1; }

if [[ ! -f .env ]]; then
  cp .env.example .env
  echo "Creado .env desde .env.example"
fi

port_busy() {
  (exec 3<>"/dev/tcp/127.0.0.1/$1") 2>/dev/null && { exec 3>&- 3<&-; return 0; }
  return 1
}

find_free_port() {
  local port="$1"
  while port_busy "$port"; do
    port=$((port + 1))
  done
  echo "$port"
}

if [[ -z "${API_PORT:-}" ]]; then
  API_PORT="$(find_free_port 8080)"
elif port_busy "$API_PORT"; then
  echo "Puerto $API_PORT ocupado. Quita API_PORT para elegir uno libre solo, o elige otro puerto." >&2
  exit 1
fi

if [[ -z "${DEMO_PORT:-}" ]]; then
  DEMO_PORT="$(find_free_port 3000)"
elif port_busy "$DEMO_PORT"; then
  echo "Puerto $DEMO_PORT ocupado. Quita DEMO_PORT para elegir uno libre solo, o elige otro puerto." >&2
  exit 1
fi

export API_PORT DEMO_PORT

echo "Demo: http://localhost:$DEMO_PORT (API: http://localhost:$API_PORT)"

docker compose up --build $DETACH

if [[ -z "$DETACH" ]]; then
  echo "Modo foreground: Ctrl+C detiene el stack."
  exit 0
fi

wait_code() {
  local url="$1" want="$2" tries=60 code="000"
  while [[ $tries -gt 0 ]]; do
    code=$(curl -s -o /dev/null -w "%{http_code}" "$url" 2>/dev/null) || code="000"
    if [[ "$want" == "any" && "$code" != "000" ]]; then break; fi
    if [[ "$want" != "any" && "$code" == "$want" ]]; then break; fi
    sleep 2
    tries=$((tries - 1))
  done
  echo "$code"
}

DEMO_CODE="$(wait_code "http://localhost:$DEMO_PORT/" 200)"
API_CODE="$(wait_code "http://localhost:$API_PORT/" any)"
DB_USER_VAL="$(grep -E '^DB_USER=' .env | cut -d= -f2- || true)"
DB_READY="$(docker compose exec -T db pg_isready -U "${DB_USER_VAL:-cfdi}" 2>/dev/null || echo "sin respuesta")"

echo
echo "Resumen del stack:"
echo "  demo  http://localhost:$DEMO_PORT  HTTP $DEMO_CODE"
echo "  api   http://localhost:$API_PORT  HTTP $API_CODE"
echo "  db    postgres (interno)  $DB_READY"
echo "Detener: docker compose down -v"

if [[ "$DEMO_CODE" != "200" || "$API_CODE" == "000" ]]; then
  echo "Un servicio no respondió a tiempo; revisa: docker compose logs" >&2
  exit 1
fi
