#!/usr/bin/env bash
# GeoServer 字体安装脚本（宿主机 or Docker 容器）
#
# 背景：GeoServer 所在环境若无中文字体，SLD 里的 TextSymbolizer 要么静默不渲染，
#       要么把中文画成豆腐块「□□□」（有后备字体但无 CJK 覆盖）。
#       2026-09-09 在 192.168.1.124:18082 实测到「无字体」；
#       2026-12-14 又在同一环境实测到「有 577 个西文字体、fc-list :lang=zh 为空」→ 豆腐块。
#
# 覆盖的样式字体需求（script/geoserver/style/）：
#   - 污水线.xml / 雨水线.xml：font-family=SansSerif（逻辑字体，装任意物理字体即可兜底）
#   - 河道.xml / 河道线.xml：font-family="Noto Sans CJK SC, WenQuanYi Zen Hei, sans-serif"
#
# 用法：
#   ./install-fonts.sh              # 安装字体并重启 GeoServer
#   ./install-fonts.sh --no-restart # 只装字体不重启（改完手动重启）
#
# 注意：JVM 只在启动时扫描系统字体，装完必须重启 GeoServer 才生效。
#       Docker 场景下字体装在容器内，容器被重建（compose up --force-recreate / 换镜像）后会丢失，需重跑本脚本。

set -euo pipefail

RESTART=1
[[ "${1:-}" == "--no-restart" ]] && RESTART=0

restart_geoserver() {
  if [[ $RESTART -eq 0 ]]; then
    echo "==> 跳过重启（--no-restart）。请手动重启 GeoServer 后文字样式才会生效"
    return 0
  fi

  # 优先 systemd 服务（tomcat9 / tomcat10 / geoserver）
  if command -v systemctl >/dev/null 2>&1; then
    SERVICE=$(systemctl list-units --type=service --all 2>/dev/null \
      | awk '/tomcat[0-9]*\.service|geoserver\.service/{print $1; exit}')
    if [[ -n "${SERVICE}" ]]; then
      systemctl restart "${SERVICE}"
      echo "==> 已重启 ${SERVICE}"
      return 0
    fi
  fi

  # 其次 docker 容器
  if command -v docker >/dev/null 2>&1 && docker ps 2>/dev/null | grep -qi geoserver; then
    local container
    container=$(docker ps --format '{{.Names}}' | grep -i geoserver | head -1)
    docker restart "${container}" >/dev/null
    echo "==> 已重启容器 ${container}"
    return 0
  fi

  echo "警告：未自动识别 GeoServer 运行方式，请手动重启（systemd / docker / 直接运行 war）" >&2
}

verify_fonts() {
  local scope="$1"
  if ! fc-list :lang=zh 2>/dev/null | grep -qi "Noto .*CJK\|WenQuanYi"; then
    echo "警告：${scope}未检测到中文字体，河道标注可能仍无法渲染" >&2
    return 1
  fi
  echo "==> 中文字体已就绪（${scope}）"
  fc-list :lang=zh 2>/dev/null | head -3
}

# ---------------------------------------------------------------- Docker 场景
# 容器内 GeoServer 读不到宿主机字体，必须装进容器
if command -v docker >/dev/null 2>&1 && docker ps --format '{{.Names}}' 2>/dev/null | grep -qi geoserver; then
  CONTAINER=$(docker ps --format '{{.Names}}' | grep -i geoserver | head -1)
  echo "==> 检测到 GeoServer 运行在容器 ${CONTAINER}，字体装进容器内"

  docker exec "${CONTAINER}" bash -lc '
    set -e
    DEBIAN_FRONTEND=noninteractive apt-get update -qq
    # fonts-wqy-zenhei 在部分基础镜像的源里不存在，装失败不影响（Noto CJK 覆盖足够）
    DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends fonts-noto-cjk \
      || DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends fonts-wqy-zenhei
    fc-cache -f >/dev/null 2>&1
    echo -n "    容器内中文字体数: "
    fc-list :lang=zh | wc -l
  '
  restart_geoserver
  echo "==> 完成（字体装在容器内；容器重建后需重跑本脚本）"
  exit 0
fi

# ---------------------------------------------------------------- 宿主机场景
if [[ $EUID -ne 0 ]]; then
  echo "错误：宿主机安装字体请用 sudo 运行" >&2
  exit 1
fi

echo "==> 安装字体（西文 + 中文）"
apt-get update
apt-get install -y fontconfig fonts-dejavu fonts-noto-cjk
# WenQuanYi 在 Debian/Ubuntu 各版本里包名不稳定，失败不阻断
apt-get install -y fonts-wqy-zenhei || echo "    跳过 fonts-wqy-zenhei（当前源无此包）"

echo "==> 刷新字体缓存"
fc-cache -f

echo "==> 校验关键字体已就绪"
verify_fonts "" || true

restart_geoserver

echo "==> 完成"
