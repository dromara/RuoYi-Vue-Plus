#!/bin/sh
# Ubuntu 24.04 提供 Bash；保留 sh deploy.sh 的调用方式。
[ -n "${BASH_VERSION:-}" ] || exec /bin/bash "$0" "$@"
set -euo pipefail
umask 077

SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
SCRIPT_PATH="$SCRIPT_DIR/$(basename -- "$0")"
COMPOSE_FILE="$SCRIPT_DIR/docker-compose.yml"
ENV_FILE=${DEPLOY_ENV_FILE:-$SCRIPT_DIR/deploy.env}
case "$ENV_FILE" in /*) ;; *) ENV_FILE="$PWD/$ENV_FILE";; esac
BACKEND_DEFAULT=$(CDPATH= cd -- "$SCRIPT_DIR/.." && pwd)
CONFIG_KEYS='APP_NAME DATA_ROOT APP_IMAGE IMAGE_TAG TZ BACKEND_DIR WEB_DIR WITH_INFRA
BUILD_BACKEND BUILD_FRONTEND INSTALL_FRONTEND_DEPS PULL_IMAGES HEALTHCHECK_TIMEOUT
SERVER_HTTP_PORT WEB_HTTP_PORT WEB_HTTP_EXTRA_PORT WEB_HTTPS_PORT WEB_ADMIN_PORT HJ212_TCP_PORT SL651_TCP_PORT BASE_IMAGE NGINX_IMAGE
MYSQL_IMAGE MYSQL_DATABASE MYSQL_ROOT_PASSWORD DB_HOST DB_PORT DB_USERNAME DB_PASSWORD
REDIS_IMAGE REDIS_HOST REDIS_PORT REDIS_PASSWORD MINIO_IMAGE MINIO_ROOT_USER
MINIO_ROOT_PASSWORD MINIO_API_PORT MINIO_CONSOLE_PORT MINIO_BIND_IP TDENGINE_URL
JAVA_OPTS MONITOR_USERNAME MONITOR_PASSWORD JWT_SECRET MQTT_ENABLED MQTT_HOST MQTT_PORT
MQTT_USERNAME MQTT_PASSWORD MQTT_CLIENT_ID GEOSERVER_URL GEOSERVER_USERNAME GEOSERVER_PASSWORD
DOCKER_APT_URL TDENGINE_IMAGE TDENGINE_HTTP_PORT TDENGINE_USERNAME TDENGINE_PASSWORD
GEOSERVER_BASE_IMAGE GEOSERVER_IMAGE GEOSERVER_HTTP_PORT GEOSERVER_JAVA_OPTS GEOSERVER_PUBLIC_URL
MQTT_IMAGE MQTT_BIND_IP MQTT_TCP_PORT MQTT_DASHBOARD_PORT MQTT_DASHBOARD_USERNAME MQTT_DASHBOARD_PASSWORD MQTT_NODE_COOKIE
GEOSERVER_PRESERVE_SECURITY GEOSERVER_DATA_DIR TDENGINE_FQDN TDENGINE_NATIVE_PORT DATA_RESTORED RUNTIME_ROOT RELEASE_PATH M7S_HTTP_TARGET
STARSTREAM_OPENAPI_KEY'

log() { printf '[INFO] %s\n' "$*"; }
warn() { printf '[WARN] %s\n' "$*" >&2; }
die() { printf '[ERROR] %s\n' "$*" >&2; exit 1; }
command_exists() { command -v "$1" >/dev/null 2>&1; }
require_file() { [ -f "$1" ] || die "缺少文件：$1"; }

usage() {
    printf '%s\n' '用法：sh deploy.sh <命令> [服务名]
  init       按需安装 Docker/Compose，创建专属数据目录（需要 su）
  prepare-migration  拉取/构建迁移所需镜像并创建停机容器，不初始化数据库
  infra      启动内置中间件；随后人工导入已审核的生产数据库
  all        构建前后端、制作版本并发布（Docker 须先初始化）
  build      仅构建版本，不切换线上应用
  start      发布待发布版本；没有待发布版本则启动当前成功版本
  restart    重启当前成功版本，不应用源码目录的配置变更
  rollback   失败后恢复最近成功版本，否则切换上一成功版本
  stop       停止该项目全部容器，不删除容器、网络或数据
  status     查看版本和容器状态（只读）
  logs [服务名]  查看日志（只读）
  health     执行只读健康巡检（容器/Redis/后端/Nginx/磁盘）
  check      校验配置、平台、Docker/Compose（只读）
  monitor-install  安装并启用 systemd 健康巡检定时器（需要 root）
  help       显示帮助

首次使用：cp deploy.env.example deploy.env; chmod 600 deploy.env
编辑配置后执行 init，再执行 infra 并导入生产数据库，最后执行 all。
自定义配置：DEPLOY_ENV_FILE=/绝对路径/deploy.env sh deploy.sh all
说明：不会自动执行 MySQL 业务 SQL，不会自动删除旧版本或修改 Docker daemon.json。
Nginx 配置与前端静态文件位于 DATA_ROOT/nginx（conf/html/cert），可现场修改，发版只更新 html。'
}

load_env_file() {
    local key value line number=0 seen=' ' allowed
    allowed=" $(printf '%s' "$CONFIG_KEYS" | tr '\n' ' ') "
    require_file "$ENV_FILE"
    for key in $CONFIG_KEYS; do unset "$key"; done
    while IFS= read -r line || [ -n "$line" ]; do
        number=$((number + 1))
        line=${line%$'\r'}
        [[ "$line" =~ ^[[:space:]]*(#|$) ]] && continue
        [[ "$line" =~ ^([A-Z][A-Z0-9_]*)=(.*)$ ]] || die "配置第 $number 行格式错误；仅支持 KEY=VALUE"
        key=${BASH_REMATCH[1]}; value=${BASH_REMATCH[2]}
        [[ "$allowed" == *" $key "* ]] || die "不支持的配置项：$key"
        [[ "$seen" != *" $key "* ]] || die "重复配置项：$key"
        seen="$seen$key "
        case "$value" in
            \"*\") value=${value:1:${#value}-2} ;;
            \'*\') value=${value:1:${#value}-2} ;;
            \"*|\'*) die "$key 引号未闭合或包含不支持的行尾注释" ;;
            *) [[ "$value" != *' #'* ]] || die "$key 不支持行尾注释，请独立成行" ;;
        esac
        [[ "$value" != *$'\r'* ]] || die "$key 包含非法控制字符"
        export "$key=$value"
    done < "$ENV_FILE"
}

load_env() {
    load_env_file
    export APP_NAME=${APP_NAME:-nanda-gis} DATA_ROOT=${DATA_ROOT:-/data/nanda-gis}
    export APP_IMAGE=${APP_IMAGE:-nanda-gis-server} IMAGE_TAG=${IMAGE_TAG:-} TZ=${TZ:-Asia/Shanghai}
    BACKEND_DIR=${BACKEND_DIR:-$BACKEND_DEFAULT}
    WEB_DIR=${WEB_DIR:-$(dirname -- "$BACKEND_DIR")/nanda-gis-web}
    WITH_INFRA=${WITH_INFRA:-1}
    BUILD_BACKEND=${BUILD_BACKEND:-1}; BUILD_FRONTEND=${BUILD_FRONTEND:-1}
    INSTALL_FRONTEND_DEPS=${INSTALL_FRONTEND_DEPS:-1}; PULL_IMAGES=${PULL_IMAGES:-1}
    HEALTHCHECK_TIMEOUT=${HEALTHCHECK_TIMEOUT:-240}
    SERVER_HTTP_PORT=${SERVER_HTTP_PORT:-8080}; WEB_HTTP_PORT=${WEB_HTTP_PORT:-80}
    BASE_IMAGE=${BASE_IMAGE:-}
    # 冷恢复保留用户库；官方入口使用默认值可跳过首次 ALTER USER。
    export TDENGINE_INIT_PASSWORD=${TDENGINE_PASSWORD:-}
    [ "${DATA_RESTORED:-false}" != true ] || export TDENGINE_INIT_PASSWORD=taosdata
    STATE_DIR="$DATA_ROOT/.${APP_NAME}-deploy"
    RELEASE_DIR="$DATA_ROOT/releases"
    CURRENT_TAG_FILE="$STATE_DIR/current-tag"
    PREVIOUS_TAG_FILE="$STATE_DIR/previous-tag"
    PENDING_TAG_FILE="$STATE_DIR/pending-tag"
    FAILED_TAG_FILE="$STATE_DIR/failed-tag"
}

validate_tag() {
    [[ "$1" =~ ^[a-zA-Z0-9_][a-zA-Z0-9_.-]{0,127}$ ]] || die "无效版本号（禁止路径字符）：$1"
}

validate_identity() {
    [[ "$APP_NAME" =~ ^[a-z0-9][a-z0-9_-]*$ ]] || die 'APP_NAME 只允许小写字母、数字、下划线和连字符'
    [[ "$DATA_ROOT" == /*/* && "$DATA_ROOT" != */ ]] || die 'DATA_ROOT 必须是专属绝对目录，例如 /data/nanda-gis'
    [[ "$(realpath -m -- "$DATA_ROOT")" == "$DATA_ROOT" ]] || die 'DATA_ROOT 不允许符号链接、.. 或重复斜杠'
    [[ "$DATA_ROOT" != *$'\n'* && "$DATA_ROOT" != *:* && "$DATA_ROOT" != *,* ]] || die 'DATA_ROOT 包含不支持的路径字符'
    [ -z "$IMAGE_TAG" ] || validate_tag "$IMAGE_TAG"
    [[ "$WITH_INFRA" == 0 || "$WITH_INFRA" == 1 ]] || die 'WITH_INFRA 只能为 0 或 1'
}

validate_config() {
    local key value port restored=${DATA_RESTORED:-false}
    [[ "$restored" == true || "$restored" == false ]] || die 'DATA_RESTORED 只能为 true 或 false'
    [[ "${GEOSERVER_PRESERVE_SECURITY:-false}" == true || "${GEOSERVER_PRESERVE_SECURITY:-false}" == false ]] || die 'GEOSERVER_PRESERVE_SECURITY 只能为 true 或 false'
    if [ "$restored" = true ]; then
        [[ "${GEOSERVER_PRESERVE_SECURITY:-false}" == true ]] || die '恢复原始数据必须启用 GEOSERVER_PRESERVE_SECURITY'
        warn '使用恢复的原始账号；请确保已同步源密码，迁移验收后单独轮换生产凭据'
    fi
    validate_identity
    for key in BUILD_BACKEND BUILD_FRONTEND INSTALL_FRONTEND_DEPS PULL_IMAGES; do
        [[ "${!key}" == 0 || "${!key}" == 1 ]] || die "$key 只能为 0 或 1"
    done
    [[ "$HEALTHCHECK_TIMEOUT" =~ ^[1-9][0-9]{0,3}$ ]] || die 'HEALTHCHECK_TIMEOUT 必须为 1~9999 秒'
    for key in SERVER_HTTP_PORT WEB_HTTP_PORT WEB_HTTP_EXTRA_PORT WEB_HTTPS_PORT WEB_ADMIN_PORT HJ212_TCP_PORT SL651_TCP_PORT DB_PORT REDIS_PORT MINIO_API_PORT MINIO_CONSOLE_PORT MQTT_PORT TDENGINE_HTTP_PORT TDENGINE_NATIVE_PORT GEOSERVER_HTTP_PORT MQTT_TCP_PORT MQTT_DASHBOARD_PORT; do
        port=${!key:-}
        [ -n "$port" ] || continue
        [[ "$port" =~ ^[1-9][0-9]{0,4}$ ]] && ((port <= 65535)) || die "$key 不是有效端口"
    done
    for key in DB_HOST DB_USERNAME DB_PASSWORD MYSQL_DATABASE REDIS_HOST REDIS_PASSWORD TDENGINE_URL TDENGINE_USERNAME TDENGINE_PASSWORD MONITOR_USERNAME MONITOR_PASSWORD JWT_SECRET GEOSERVER_URL GEOSERVER_USERNAME GEOSERVER_PASSWORD; do
        value=${!key:-}
        [[ -n "$value" && "$value" != *CHANGE_ME* ]] || die "$key 未设置生产值"
    done
    for key in DB_PASSWORD REDIS_PASSWORD MONITOR_PASSWORD JWT_SECRET; do
        value=${!key}
        if [[ "$restored" != true || "$key" != DB_PASSWORD ]]; then
            ((${#value} >= 12)) || die "$key 至少需要 12 个字符"
        fi
        [[ "$value" != *$'\n'* ]] || die "$key 禁止换行"
    done
    ((${#JWT_SECRET} >= 32)) || die 'JWT_SECRET 至少需要 32 个随机字符'
    [[ "$MONITOR_USERNAME" != *:* && "$MONITOR_USERNAME" != *$'\n'* ]] || die 'MONITOR_USERNAME 不能包含冒号或换行'
    if [ "$WITH_INFRA" = 1 ]; then
        for key in MYSQL_ROOT_PASSWORD MINIO_ROOT_PASSWORD; do
            value=${!key:-}
            if [[ "$restored" != true || "$key" != MYSQL_ROOT_PASSWORD ]]; then
                [[ "$value" != *CHANGE_ME* && ${#value} -ge 12 ]] || die "$key 至少需要 12 个字符且不能是占位值"
            else
                [[ -n "$value" && "$value" != *CHANGE_ME* ]] || die '请填写恢复库的原 MYSQL_ROOT_PASSWORD'
            fi
        done
        [[ "$DB_USERNAME" != root || "$restored" == true ]] || die '新建内置 MySQL 需要非 root 业务账号；恢复原数据时使用 DATA_RESTORED=true'
        [[ "$DB_HOST" == mysql && "${DB_PORT:-3306}" == 3306 ]] || die '内置 MySQL 应配置 DB_HOST=mysql，DB_PORT=3306'
        [[ "$REDIS_HOST" == redis && "${REDIS_PORT:-6379}" == 6379 ]] || die '内置 Redis 应配置 REDIS_HOST=redis，REDIS_PORT=6379'
    fi
    if [ "$WITH_INFRA" = 1 ]; then
        for key in MQTT_DASHBOARD_PASSWORD MQTT_NODE_COOKIE GEOSERVER_PASSWORD; do
            value=${!key:-}
            if [[ "$restored" != true || "$key" != GEOSERVER_PASSWORD ]]; then
                [[ "$value" != *CHANGE_ME* && ${#value} -ge 12 ]] || die "$key 未设置安全生产值"
            fi
        done
        [[ "${TDENGINE_USERNAME:-}" == root && "$TDENGINE_URL" == 'jdbc:TAOS-WS://tdengine:6041?useSSL=false' ]] || die '内置 TDengine 使用 tdengine:6041 和 root 初始化账号'
        if [ "$restored" != true ]; then
            [[ "$TDENGINE_PASSWORD" =~ ^[A-Za-z0-9_]{12,64}$ ]] || die '新建内置 TDengine 密码限 12~64 位字母、数字、下划线'
        fi
        [[ "${TDENGINE_FQDN:-tdengine}" =~ ^[A-Za-z0-9][A-Za-z0-9_.-]*$ ]] || die 'TDENGINE_FQDN 必须是合法且可在容器网络解析的源节点名'
        [[ "${GEOSERVER_DATA_DIR:-/opt/geoserver_data}" == /* ]] || die 'GEOSERVER_DATA_DIR 必须是绝对路径'
        [[ "$GEOSERVER_URL" == http://geoserver:8080/geoserver ]] || die '内置 GeoServer 应使用 http://geoserver:8080/geoserver'
        [[ "${MQTT_HOST:-}" == mqtt && "${MQTT_PORT:-1883}" == 1883 ]] || die '内置 MQTT 应使用 mqtt:1883'
        [[ "${MQTT_USERNAME:-}" =~ ^[A-Za-z0-9_-]+$ ]] || die 'MQTT_USERNAME 仅支持字母数字下划线连字符'
        value=${MQTT_PASSWORD:-}
        [[ "$value" != *CHANGE_ME* && ${#value} -ge 12 ]] || die '内置 MQTT 需要至少12位平台密码'
        [[ -n "${MQTT_DASHBOARD_USERNAME:-}" ]] || die '必须配置 MQTT_DASHBOARD_USERNAME'
    fi
    [[ "$GEOSERVER_URL" =~ ^https?://[A-Za-z0-9._:-]+(/[A-Za-z0-9._/-]+)?$ ]] || die 'GEOSERVER_URL 必须是无凭据、无查询参数的 HTTP(S) 基地址'
    if [ -n "${M7S_HTTP_TARGET:-}" ]; then
        # 该值会原样写入 Nginx 配置，必须严格限定为无路径参数的 HTTP(S) 主机地址。
        [[ "$M7S_HTTP_TARGET" =~ ^https?://[A-Za-z0-9._:-]+$ ]] || die 'M7S_HTTP_TARGET 必须形如 http://主机:端口'
    fi
    if [ "${MQTT_ENABLED:-false}" = true ]; then
        [[ -n "${MQTT_HOST:-}" && -n "${MQTT_CLIENT_ID:-}" ]] || die '开启 MQTT 必须配置 Broker 地址和唯一客户端 ID'
        [[ -n "${MQTT_USERNAME:-}" && "${MQTT_PASSWORD:-}" != *CHANGE_ME* && ${#MQTT_PASSWORD} -ge 12 ]] || die '开启 MQTT 必须配置账号及至少12位密码'
    elif [ "${MQTT_ENABLED:-false}" != false ]; then
        die 'MQTT_ENABLED 只能为 true 或 false'
    fi
    local mode
    mode=$(stat -c '%a' "$ENV_FILE")
    [[ "$mode" == 600 || "$mode" == 400 ]] || die "配置包含生产密码，请执行 chmod 600 '$ENV_FILE'"
}

check_platform() {
    [[ "$(uname -s)" == Linux && "$(uname -m)" == x86_64 ]] || die '部署执行仅支持 Linux x86_64'
    # shellcheck disable=SC1091
    . /etc/os-release
    [[ "$ID" == ubuntu && "$VERSION_ID" == 24.04 ]] || die '部署执行仅支持 Ubuntu 24.04'
}

build_backend() {
    if [ "$BUILD_BACKEND" = 1 ]; then
        command_exists java || die '需要 JDK 21+'
        local version
        version=$(java -version 2>&1 | sed -n '1s/.*version "\([0-9]*\).*/\1/p')
        [[ "$version" =~ ^[0-9]+$ ]] && ((version >= 21)) || die '需要 JDK 21+'
        if command_exists mvn; then
            (cd "$BACKEND_DIR" && mvn -B -Pprod -pl ruoyi-admin -am -Dmaven.test.skip=true clean package)
        else
            require_file "$BACKEND_DIR/mvnw"
            (cd "$BACKEND_DIR" && sh ./mvnw -B -Pprod -pl ruoyi-admin -am -Dmaven.test.skip=true clean package)
        fi
    fi
    require_file "$BACKEND_DIR/ruoyi-admin/target/ruoyi-admin.jar"
}

build_frontend() {
    if [ "$BUILD_FRONTEND" = 1 ]; then
        command_exists node && command_exists pnpm || die '需要 Node.js 22.18+/24 和 pnpm 11+'
        node -e 'const [a,b]=process.versions.node.split(".").map(Number);process.exit((a===22&&b>=18)||a===24?0:1)' || die '需要 Node.js 22.18+/24'
        local version
        version=$(pnpm --version); version=${version%%.*}
        [[ "$version" =~ ^[0-9]+$ ]] && ((version >= 11)) || die '需要 pnpm 11+'
        if [ "$INSTALL_FRONTEND_DEPS" = 1 ]; then
            require_file "$WEB_DIR/pnpm-lock.yaml"
            (cd "$WEB_DIR" && pnpm install --frozen-lockfile)
        fi
        (cd "$WEB_DIR" && pnpm build)
    fi
    require_file "$WEB_DIR/dist/index.html"
}

generate_tag() {
    local sha=nogit
    if [ -n "$IMAGE_TAG" ]; then printf '%s\n' "$IMAGE_TAG"; return; fi
    sha=$(git -C "$BACKEND_DIR" rev-parse --short=8 HEAD 2>/dev/null) || sha=nogit
    printf '%s-%s\n' "$(date '+%Y%m%d%H%M%S')" "$sha"
}

run_as_root() {
    if [ "$(id -u)" = 0 ]; then
        DEPLOY_ENV_FILE="$ENV_FILE" /bin/bash "$SCRIPT_PATH" __root "$@"
    else
        local cmd arg
        printf -v cmd 'DEPLOY_ENV_FILE=%q /bin/bash %q __root' "$ENV_FILE" "$SCRIPT_PATH"
        for arg in "$@"; do printf -v cmd '%s %q' "$cmd" "$arg"; done
        log 'Docker 阶段需要 root 权限，请输入 su 的 root 密码（不使用 sudo）。'
        su - root -s /bin/bash -c "$cmd"
    fi
}

require_docker() {
    command_exists docker || die '未安装 Docker；先执行 sh deploy.sh init'
    docker info >/dev/null 2>&1 || die 'Docker daemon 不可用；请先排查服务状态'
    local version
    version=$(docker compose version --short)
    version=${version#v}
    [[ "$version" =~ ^([0-9]+)\.([0-9]+) ]] || die '无法解析 Docker Compose 版本'
    ((BASH_REMATCH[1] > 2 || (BASH_REMATCH[1] == 2 && BASH_REMATCH[2] >= 20))) || die '需要 docker compose >= 2.20'
    command_exists curl && command_exists python3 || die '需要 curl 和 python3；可通过 init 安装'
}

install_docker() {
    if command_exists docker; then
        docker compose version >/dev/null 2>&1 || die '已有 Docker 缺少 Compose 插件；请按现有安装渠道补装，不自动替换'
    else
        local url=${DOCKER_APT_URL:-https://download.docker.com/linux/ubuntu}
        [[ "$url" == https://* && "$url" != *[[:space:]]* ]] || die 'DOCKER_APT_URL 必须是 HTTPS 地址'
        local key=/etc/apt/keyrings/nanda-docker.asc source=/etc/apt/sources.list.d/nanda-docker.list
        [ ! -e "$source" ] && [ ! -e "$key" ] || die 'Docker APT 配置已存在；请检查后自行处理，脚本不覆盖'
        dpkg-query -W -f='${Status}\n' docker.io containerd runc podman-docker 2>/dev/null | grep -q 'install ok installed' && die '存在冲突运行时软件包；请先人工核实，脚本不会自动卸载'
        apt-get update
        DEBIAN_FRONTEND=noninteractive apt-get install -y ca-certificates curl
        install -d -m 0755 /etc/apt/keyrings
        curl -fsSL "$url/gpg" -o "$key"
        chmod 0644 "$key"
        printf 'deb [arch=amd64 signed-by=%s] %s noble stable\n' "$key" "$url" > "$source"
        chmod 0644 "$source"
        apt-get update
        DEBIAN_FRONTEND=noninteractive apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
    fi
    if ! command_exists curl || ! command_exists python3; then
        apt-get update
        DEBIAN_FRONTEND=noninteractive apt-get install -y curl python3
    fi
    systemctl enable --now docker
    require_docker
}

compose() {
    local options=(--project-name "$APP_NAME" --env-file /dev/null -f "$COMPOSE_FILE")
    [ "$WITH_INFRA" = 0 ] || options+=(--profile infra)
    # 配置由唯一的字面量解析器导出，避免 Compose 再展开密码中的 $。
    COMPOSE_PROFILES= COMPOSE_FILE= docker compose "${options[@]}" "$@"
}

prepare_runtime() {
    local marker="$DATA_ROOT/.deployment-owner" dir
    if [ ! -f "$marker" ]; then
        [ ! -d "$DATA_ROOT" ] || [ -z "$(find "$DATA_ROOT" -mindepth 1 -maxdepth 1 -print -quit)" ] || die "拒绝接管非空目录：$DATA_ROOT"
        mkdir -p "$DATA_ROOT"
        printf '%s\n' "$APP_NAME" > "$marker"
    fi
    [[ "$(<"$marker")" == "$APP_NAME" ]] || die 'DATA_ROOT 已被其他项目占用'
    for dir in "$STATE_DIR" "$RELEASE_DIR" "$DATA_ROOT/redis/conf" "$DATA_ROOT/redis/data" "$DATA_ROOT/mysql/data" "$DATA_ROOT/minio/data" "$DATA_ROOT/server/logs" "$DATA_ROOT/server/temp" "$DATA_ROOT/nginx/conf" "$DATA_ROOT/nginx/html" "$DATA_ROOT/nginx/cert" "$DATA_ROOT/tdengine/data" "$DATA_ROOT/tdengine/log" "$DATA_ROOT/geoserver/data" "$DATA_ROOT/geoserver/upload-gis" "$DATA_ROOT/geoserver/uav-gis" "$DATA_ROOT/mqtt/data" "$DATA_ROOT/mqtt/log" "$DATA_ROOT/mqtt/conf"; do
        [[ "$(realpath -m -- "$dir")" == "$dir" ]] || die "运行目录禁止符号链接：$dir"
        [ -d "$dir" ] || mkdir -p "$dir"
    done
    chmod 700 "$STATE_DIR" "$RELEASE_DIR"
    # Redis 模板不含密码；只在首次初始化写入，后续不覆盖现场修改。
    if [ ! -e "$DATA_ROOT/redis/conf/redis.conf" ]; then
        install -m 0644 "$SCRIPT_DIR/redis/redis.conf.tpl" "$DATA_ROOT/redis/conf/redis.conf"
    fi
    # Nginx 配置同样由宿主机持久管理：首装按模板渲染，之后不覆盖现场修改。
    if [ ! -e "$DATA_ROOT/nginx/conf/nginx.conf" ]; then
        render_nginx_conf > "$DATA_ROOT/nginx/conf/nginx.conf.tmp" &&
            chmod 0644 "$DATA_ROOT/nginx/conf/nginx.conf.tmp" &&
            mv -f -- "$DATA_ROOT/nginx/conf/nginx.conf.tmp" "$DATA_ROOT/nginx/conf/nginx.conf" ||
            die '生成 Nginx 配置失败'
    fi
    exec 9> "$STATE_DIR/deploy.lock"
    flock -n 9 || die '另一个部署操作正在运行'
    if [ "$WITH_INFRA" = 1 ]; then
        for dir in "$DATA_ROOT/mqtt/data" "$DATA_ROOT/mqtt/log"; do
            # EMQX 官方镜像以 1000:1000 运行；不递归修改已有数据的所有权。
            chown 1000:1000 "$dir"
            chmod 750 "$dir"
        done
        if [ ! -e "$DATA_ROOT/mqtt/conf/emqx.conf" ]; then
            install -m 0644 "$SCRIPT_DIR/mqtt/emqx.conf" "$DATA_ROOT/mqtt/conf/emqx.conf"
        fi
        if [ ! -e "$DATA_ROOT/mqtt/conf/gis-acl.conf" ]; then
            printf '{allow, {username, "%s"}, all, ["#"]}.\n{deny, all}.\n' "$MQTT_USERNAME" > "$DATA_ROOT/mqtt/conf/gis-acl.conf"
            chmod 0644 "$DATA_ROOT/mqtt/conf/gis-acl.conf"
        fi
    fi
}

read_state_tag() {
    local value=''
    if [ -f "$1" ]; then
        IFS= read -r value < "$1" || true
        [ -z "$value" ] || validate_tag "$value"
    fi
    printf '%s' "$value"
}

write_state_tag() {
    validate_tag "$2"
    printf '%s\n' "$2" > "$1.tmp"
    mv -f -- "$1.tmp" "$1"
}

render_nginx_conf() {
    # 输出按当前环境渲染的 Nginx 配置：替换 GeoServer 地址；M7S_HTTP_TARGET 为空时整块移除流媒体转发。
    python3 - "$SCRIPT_DIR/nginx/nginx.conf" "${GEOSERVER_URL:-http://geoserver:8080/geoserver}" "${M7S_HTTP_TARGET:-}" <<'PY'
import re
import sys

path, geoserver, m7s = sys.argv[1], sys.argv[2], sys.argv[3]
with open(path, encoding='utf-8') as handle:
    text = handle.read()
text = text.replace('http://geoserver:8080/geoserver', geoserver.rstrip('/'))
block = re.search(r'[ \t]*# >>> M7S 流媒体转发.*?# <<< M7S 流媒体转发[^\n]*\n', text, re.S)
if block is None:
    raise SystemExit('nginx 模板缺少 M7S 标记块')
if m7s:
    text = text.replace('http://127.0.0.1:8010', m7s.rstrip('/'))
else:
    text = text[:block.start()] + text[block.end():]
sys.stdout.write(text)
PY
}

stage_frontend_release() {
    local tag=$1 target="$RELEASE_DIR/$1"
    validate_tag "$tag"
    [ ! -e "$target" ] || die "版本 $tag 已存在，禁止覆盖；请使用新 IMAGE_TAG"
    require_file "$WEB_DIR/dist/index.html"
    [[ -z "$(find "$WEB_DIR/dist" -type l -print -quit)" ]] || die '前端产物包含符号链接，请先处理'
    mkdir "$target"
    mkdir "$target/web" "$target/config"
    cp -R "$WEB_DIR/dist/." "$target/web/"
    chmod -R a+rX "$target/web"
    # Nginx 配置与静态文件持久挂载在 DATA_ROOT/nginx（prepare_runtime 首装配置、start 同步 html），不随版本目录发布。
    cp "$SCRIPT_DIR/config/application-prod.yml" "$target/config/application-prod.yml"
    cp "$SCRIPT_DIR/docker-compose.yml" "$target/docker-compose.yml"
    cp "$ENV_FILE" "$target/deploy.env"
    chmod 600 "$target/deploy.env"
}

select_release() {
    local tag=$1 original_root=$DATA_ROOT original_name=$APP_NAME source_env=$ENV_FILE
    validate_tag "$tag"
    local selected="$RELEASE_DIR/$tag"
    require_file "$selected/deploy.env"
    ENV_FILE="$selected/deploy.env"
    load_env
    ENV_FILE=$source_env
    [[ "$DATA_ROOT" == "$original_root" && "$APP_NAME" == "$original_name" ]] || die '版本配置与当前项目不匹配'
    export IMAGE_TAG=$tag RELEASE_PATH=$selected RUNTIME_ROOT=$selected
    COMPOSE_FILE="$selected/docker-compose.yml"
    require_file "$COMPOSE_FILE"
}

wait_for_url() {
    local name=$1 url=$2 timeout=$3 begin=$SECONDS body
    while :; do
        if [[ "$url" == */actuator/health ]]; then
            if body=$(curl --noproxy '*' -fsS --max-time 5 --user "$MONITOR_USERNAME:$MONITOR_PASSWORD" "$url" 2>/dev/null) &&
                printf '%s' "$body" | python3 -c 'import json,sys; sys.exit(0 if json.load(sys.stdin).get("status") == "UP" else 1)' 2>/dev/null; then
                log "$name 健康检查通过"; return 0
            fi
        elif curl --noproxy '*' -fsS --max-time 5 "$url" >/dev/null 2>&1; then
            log "$name 健康检查通过"; return 0
        fi
        ((SECONDS - begin < timeout)) || { warn "$name 健康检查超时"; return 1; }
        sleep 3
    done
}

wait_for_services() {
    wait_for_url 后端 "http://127.0.0.1:${SERVER_HTTP_PORT}/actuator/health" "$HEALTHCHECK_TIMEOUT" || return 1
    wait_for_url 前端 "http://127.0.0.1:${WEB_HTTP_PORT}/index.html" "$HEALTHCHECK_TIMEOUT" || return 1
}

prepare_geoserver_image() {
    [ "$WITH_INFRA" = 1 ] || return 0
    local image=${GEOSERVER_IMAGE:-nanda-gis-geoserver:2.28.2-fonts-v2}
    if ! docker image inspect "$image" >/dev/null 2>&1; then
        docker build --platform linux/amd64 --build-arg "BASE_IMAGE=${GEOSERVER_BASE_IMAGE:-docker.osgeo.org/geoserver:2.28.2}" \
            -t "$image" "$SCRIPT_DIR/geoserver"
    fi
}

start_infra() {
    [ "$WITH_INFRA" = 1 ] || return 0
    compose up -d --wait --wait-timeout "$HEALTHCHECK_TIMEOUT" "$@" mysql redis minio tdengine geoserver mqtt || return 1
    python3 "$SCRIPT_DIR/mqtt/bootstrap.py" || return 1
}

sync_web_static() {
    # 前端静态文件挂载在 DATA_ROOT/nginx/html；每次发布用版本目录内容原子替换，失败不影响当前线上文件。
    local src="$RELEASE_PATH/web" dst="$DATA_ROOT/nginx/html"
    require_file "$src/index.html"
    [[ -z "$(find "$src" -type l -print -quit)" ]] || die '前端产物包含符号链接，请先处理'
    mkdir -p -- "$DATA_ROOT/nginx"
    rm -rf -- "${dst}.next" "${dst}.prev"
    cp -R -- "$src" "${dst}.next"
    chmod -R a+rX -- "${dst}.next"
    [ ! -d "$dst" ] || mv -- "$dst" "${dst}.prev"
    mv -- "${dst}.next" "$dst"
    rm -rf -- "${dst}.prev"
}

start_version() {
    local tag=$1
    # 条件调用会禁用 Bash errexit；所有失败必须显式向上传递。
    select_release "$tag" || return 1
    sync_web_static || return 1
    start_infra --no-recreate || return 1
    compose up -d --no-deps --force-recreate server || return 1
    wait_for_url 后端 "http://127.0.0.1:${SERVER_HTTP_PORT}/actuator/health" "$HEALTHCHECK_TIMEOUT" || return 1
    compose run --rm --no-deps nginx nginx -t || return 1
    compose up -d --no-deps --force-recreate nginx || return 1
    wait_for_services || return 1
}

record_successful_release() {
    local tag=$1 old
    old=$(read_state_tag "$CURRENT_TAG_FILE")
    if [ -n "$old" ] && [ "$old" != "$tag" ]; then write_state_tag "$PREVIOUS_TAG_FILE" "$old"; fi
    write_state_tag "$CURRENT_TAG_FILE" "$tag"
    rm -f -- "$PENDING_TAG_FILE" "$FAILED_TAG_FILE"
}

publish() {
    local tag=$1
    validate_tag "$tag"
    require_file "$RELEASE_DIR/$tag/ready"
    select_release "$tag"
    docker image inspect "$APP_IMAGE:$tag" >/dev/null 2>&1 || die "版本镜像不存在：$APP_IMAGE:$tag"
    write_state_tag "$FAILED_TAG_FILE" "$tag"
    if start_version "$tag"; then
        record_successful_release "$tag"
        log "发布成功：$tag"
    else
        compose ps >&2 || true
        compose logs --tail=100 server nginx >&2 || true
        die '发布失败，成功版本记录未更新。排查后执行 start 重试或 rollback 恢复最近成功版本。'
    fi
}

root_build() {
    local tag=$1
    validate_tag "$tag"
    [ ! -e "$RELEASE_DIR/$tag" ] || die "版本已存在：$tag"
    if docker image inspect "$APP_IMAGE:$tag" >/dev/null 2>&1; then die "镜像已存在：$APP_IMAGE:$tag；禁止覆盖"; fi
    stage_frontend_release "$tag"
    local args=(--platform linux/amd64 -t "$APP_IMAGE:$tag")
    [ -z "$BASE_IMAGE" ] || args+=(--build-arg "BASE_IMAGE=$BASE_IMAGE")
    docker build "${args[@]}" "$BACKEND_DIR/ruoyi-admin"
    select_release "$tag"
    compose config -q
    if [ "$PULL_IMAGES" = 1 ]; then
        compose pull nginx
        # 中间件镜像只在 infra 显式更新，普通应用发布不主动升级数据库。
    fi
    prepare_geoserver_image
    touch "$RELEASE_PATH/ready"
    write_state_tag "$PENDING_TAG_FILE" "$tag"
    log "版本已构建：$tag"
}

resolve_start_tag() {
    local tag
    tag=$(read_state_tag "$PENDING_TAG_FILE")
    [ -n "$tag" ] || tag=$(read_state_tag "$CURRENT_TAG_FILE")
    [ -n "$tag" ] || die '没有待发布或成功版本，请先 build/all'
    printf '%s' "$tag"
}

install_monitor() {
    local target=/usr/local/sbin/${APP_NAME}-health
    local service=/etc/systemd/system/${APP_NAME}-health.service
    local timer=/etc/systemd/system/${APP_NAME}-health.timer
    install -m 0755 "$SCRIPT_DIR/healthcheck.py" "$target"
    cat > "$service" <<EOF
[Unit]
Description=${APP_NAME} 部署健康巡检
After=docker.service
Requires=docker.service

[Service]
Type=oneshot
ExecStart=/usr/bin/python3 $target --data-root $DATA_ROOT
Nice=10
EOF
    cat > "$timer" <<EOF
[Unit]
Description=${APP_NAME} 部署健康巡检定时器

[Timer]
OnBootSec=2min
OnUnitActiveSec=1min
Unit=${APP_NAME}-health.service

[Install]
WantedBy=timers.target
EOF
    chmod 0644 "$service" "$timer"
    systemctl daemon-reload
    systemctl enable --now "${APP_NAME}-health.timer"
    log "健康巡检已安装：${APP_NAME}-health.timer（每分钟执行；journalctl -u ${APP_NAME}-health.service 查看结果）"
}

root_main() {
    local action=${1:-help} tag=''
    [ "$#" -eq 0 ] || shift
    [ "$(id -u)" = 0 ] || die '内部 Docker 阶段需要 root'
    load_env
    check_platform
    validate_identity
    case "$action" in
        status|logs|stop|health)
            require_docker
            if [ "$action" = health ]; then
                python3 "$SCRIPT_DIR/healthcheck.py" --env-file "$ENV_FILE"
                return
            fi
            tag=$(read_state_tag "$FAILED_TAG_FILE")
            [ -n "$tag" ] || tag=$(read_state_tag "$CURRENT_TAG_FILE")
            [ -z "$tag" ] || select_release "$tag"
            case "$action" in
                status)
                    printf '当前成功版本：%s\n待发布版本：%s\n上一成功版本：%s\n未完成发布：%s\n' \
                        "$(read_state_tag "$CURRENT_TAG_FILE")" "$(read_state_tag "$PENDING_TAG_FILE")" \
                        "$(read_state_tag "$PREVIOUS_TAG_FILE")" "$(read_state_tag "$FAILED_TAG_FILE")"
                    compose ps -a ;;
                logs) compose logs --tail=200 -f "$@" ;;
                stop) compose --profile infra stop; log '容器已停止，数据未删除' ;;
            esac
            return ;;
        check)
            validate_config
            require_docker
            compose config -q
            log '配置、平台和 Docker Compose 检查通过（未修改服务）'
            return ;;
        monitor-install)
            validate_config
            require_docker
            install_monitor
            return ;;
        init) validate_config; install_docker; prepare_runtime; log '初始化完成；未启动容器'; return ;;
        build|deploy|infra|prepare-migration) validate_config ;;
        start|restart|rollback) ;;
        *) die "未知内部命令：$action" ;;
    esac
    require_docker
    prepare_runtime
    case "$action" in
        prepare-migration)
            [ "$WITH_INFRA" = 1 ] || die '数据卷迁移仅支持内置中间件'
            [ "$PULL_IMAGES" = 0 ] || compose pull mysql tdengine
            prepare_geoserver_image
            compose create --no-recreate mysql tdengine geoserver
            log '迁移目标容器已创建但未启动；现有容器未覆盖，请用 migration.target.json 核对实际挂载' ;;
        infra)
            [ "$WITH_INFRA" = 1 ] || die 'WITH_INFRA=0，无内置中间件需要启动'
            [ "$PULL_IMAGES" = 0 ] || compose pull mysql redis minio tdengine mqtt
            prepare_geoserver_image
            start_infra
            log '六项中间件已启动并校验 MQTT 连接。请导入 MySQL 业务数据、恢复 GeoServer 图层并配置设备用户/ACL。' ;;
        build|deploy)
            tag=${1:?缺少版本号}
            root_build "$tag"
            [ "$action" != deploy ] || publish "$tag" ;;
        start) tag=$(resolve_start_tag); publish "$tag" ;;
        restart)
            [ -z "$(read_state_tag "$FAILED_TAG_FILE")" ] || die '存在未完成发布，请先 start/rollback'
            tag=$(read_state_tag "$CURRENT_TAG_FILE")
            [ -n "$tag" ] || die '没有成功版本可重启'
            select_release "$tag"
            compose restart server
            wait_for_url 后端 "http://127.0.0.1:${SERVER_HTTP_PORT}/actuator/health" "$HEALTHCHECK_TIMEOUT"
            compose restart nginx
            wait_for_services ;;
        rollback)
            if [ -n "$(read_state_tag "$FAILED_TAG_FILE")" ]; then tag=$(read_state_tag "$CURRENT_TAG_FILE")
            else tag=$(read_state_tag "$PREVIOUS_TAG_FILE"); fi
            [ -n "$tag" ] || die '没有成功版本可回滚；首次发布失败请查看 logs 并修复后重新发布'
            publish "$tag" ;;
    esac
}

main() {
    local action=${1:-help} tag
    [ "$#" -eq 0 ] || shift
    case "$action" in
        help|-h|--help) usage; return ;;
        __root) root_main "$@"; return ;;
        all|build|init|prepare-migration|infra|start|restart|stop|status|logs|rollback|check|health|monitor-install) ;;
        *) usage >&2; die "未知命令：$action" ;;
    esac
    load_env
    check_platform
    validate_identity
    case "$action" in
        all|build)
            validate_config
            [[ "$BACKEND_DIR" == /* && "$WEB_DIR" == /* ]] || die '源码路径必须是绝对路径'
            build_backend
            build_frontend
            tag=$(generate_tag)
            if [ "$action" = all ]; then run_as_root deploy "$tag"; else run_as_root build "$tag"; fi ;;
        *) run_as_root "$action" "$@" ;;
    esac
}

main "$@"
