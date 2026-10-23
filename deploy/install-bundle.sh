#!/bin/sh
[ -n "${BASH_VERSION:-}" ] || exec /bin/bash "$0" "$@"
set -euo pipefail
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
# The assembled package places this entrypoint at its root.
if [[ "${1:-}" == verify || "${1:-}" == --help || "${1:-}" == -h ]]; then
    exec python3 "$ROOT/deploy/bundle.py" "$@"
fi
if [[ "$(id -u)" == 0 ]]; then
    exec python3 "$ROOT/deploy/bundle.py" "$@"
fi
printf -v command 'python3 %q' "$ROOT/deploy/bundle.py"
for arg in "$@"; do printf -v command '%s %q' "$command" "$arg"; done
exec su - root -s /bin/bash -c "$command"
