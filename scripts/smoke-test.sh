#!/usr/bin/env bash
set -euo pipefail
log=build/smoke.log
"${JAVA_HOME:+$JAVA_HOME/bin/}java" -jar build/libs/mopl.jar --spring.profiles.active=local \
  --server.address=127.0.0.1 --server.port=18081 > "$log" 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true' EXIT
for ((i=0; i<60; i++)); do
  kill -0 "$pid" 2>/dev/null || break
  if grep -q 'Started MoplApplication' "$log" &&
     curl -fs --max-time 3 http://127.0.0.1:18081/actuator/health | grep -q '"status":"UP"'; then
    echo "MOPL UP"
    exit 0
  fi
  sleep 1
done
echo "기동 실패. $log 확인" >&2
exit 1
