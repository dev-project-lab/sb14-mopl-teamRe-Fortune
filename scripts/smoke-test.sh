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
{
  echo "앱이 켜지지 않았습니다. 원인과 로그의 마지막 부분입니다. 전체는 $log 에 있습니다."
  grep 'Caused by:' "$log" | tail -n 3 || true
  echo "----"
  tail -n 60 "$log"
} >&2
exit 1
