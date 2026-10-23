#!/bin/sh
[ -n "${BASH_VERSION:-}" ] || exec /bin/bash "$0" "$@"
set -euo pipefail
SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
case "${1:-help}" in
    help|-h|--help) exec python3 "$SCRIPT_DIR/migration.py" --help ;;
    verify|merge) exec python3 "$SCRIPT_DIR/migration.py" "$@" ;;
esac
# 操作参数在 su 前转为绝对路径，避免 su - 切换至 /root 后读取错误文件。
args=()
while [ "$#" -gt 0 ]; do
    case "$1" in
        --config|--output|--bundle|--data-root|--journal)
            option=$1; shift
            [ "$#" -gt 0 ] || { printf '%s\n' "Missing value for $option" >&2; exit 2; }
            value=$1
            case "$value" in /*) ;; *) value="$PWD/$value";; esac
            args+=("$option" "$value") ;;
        *) args+=("$1") ;;
    esac
    shift
done
if [ "$(id -u)" = 0 ]; then
    exec python3 "$SCRIPT_DIR/migration.py" "${args[@]}"
fi
printf -v command 'python3 %q' "$SCRIPT_DIR/migration.py"
for arg in "${args[@]}"; do printf -v command '%s %q' "$command" "$arg"; done
exec su - root -s /bin/bash -c "$command"
