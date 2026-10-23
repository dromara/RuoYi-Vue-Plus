#!/bin/bash
set -euo pipefail
[[ -f /var/lib/taos/dnode/dnode.json ]] || { printf '%s\n' 'Restore complete TDengine data before startup' >&2; exit 1; }
# No init SQL or password changes; supervise both processes and avoid recursive group SIGTERM.
taosd &
database=$!
adapter=''
stop() {
    trap - TERM INT
    [ -z "$adapter" ] || kill -TERM "$adapter" 2>/dev/null || true
    kill -TERM "$database" 2>/dev/null || true
    [ -z "$adapter" ] || wait "$adapter" 2>/dev/null || true
    wait "$database" 2>/dev/null || true
}
trap 'stop; exit 0' TERM INT
for ((i=0;i<120;i++)); do
    kill -0 "$database" 2>/dev/null || { wait "$database" || true; exit 1; }
    if taos -h "${TAOS_FQDN:-tdengine}" -u root -p"$TDENGINE_PASSWORD" -s 'SELECT SERVER_VERSION()' >/dev/null 2>&1; then break; fi
    sleep 1
done
if ((i == 120)); then stop; exit 1; fi
taosadapter &
adapter=$!
set +e
wait -n "$database" "$adapter"
result=$?
set -e
stop
((result != 0)) || result=1
exit "$result"
