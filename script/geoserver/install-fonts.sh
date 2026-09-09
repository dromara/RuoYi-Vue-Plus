#!/usr/bin/env bash
# GeoServer 服务器字体安装脚本（Ubuntu）
#
# 背景：GeoServer 所在机器若无任何系统字体，JVM 的逻辑字体（SansSerif/Dialog）会失效，
#       SLD 中所有 TextSymbolizer 静默不渲染（不报错，瓦片里就是没有文字）。
#       于 2026-09-09 在 192.168.1.124:18082 实测确认过该问题。
#
# 覆盖的样式字体需求（script/geoserver/style/）：
#   - 污水线.xml / 雨水线.xml：font-family=SansSerif（逻辑字体，装任意物理字体即可兜底）
#   - 河道.xml：font-family="Noto Sans CJK SC, WenQuanYi Zen Hei, sans-serif"
#
# 用法：
#   sudo ./install-fonts.sh              # 安装字体并重启 GeoServer
#   sudo ./install-fonts.sh --no-restart # 只装字体不重启（改完手动重启）
#
# 注意：JVM 只在启动时扫描系统字体，装完必须重启 GeoServer 才生效。

set -euo pipefail

RESTART=1
[[ "${1:-}" == "--no-restart" ]] && RESTART=0

if [[ $EUID -ne 0 ]]; then
  echo "错误：请用 sudo 运行" >&2
  exit 1
fi

echo "==> 安装字体（西文 + 中文）"
apt-get update
apt-get install -y fontconfig fonts-dejavu fonts-noto-cjk fonts-wqy-zenhei

echo "==> 刷新字体缓存"
fc-cache -f

echo "==> 校验关键字体已就绪"
fc-list | grep -i "Noto Sans CJK" | head -3
if ! fc-list | grep -qi "Noto Sans CJK"; then
  echo "警告：未检测到 Noto Sans CJK，河道标注可能无法渲染" >&2
fi

if [[ $RESTART -eq 0 ]]; then
  echo "==> 跳过重启（--no-restart）。请手动重启 GeoServer 后文字样式才会生效"
  exit 0
fi

echo "==> 重启 GeoServer"
# 优先 systemd 服务（tomcat9 / tomcat10 / geoserver）
SERVICE=$(systemctl list-units --type=service --all 2>/dev/null \
  | awk '/tomcat[0-9]*\.service|geoserver\.service/{print $1; exit}')
if [[ -n "${SERVICE}" ]]; then
  systemctl restart "${SERVICE}"
  echo "    已重启 ${SERVICE}"
  exit 0
fi

# 其次 docker 容器
if command -v docker >/dev/null 2>&1 && docker ps 2>/dev/null | grep -qi geoserver; then
  CONTAINER=$(docker ps --format '{{.Names}}' | grep -i geoserver | head -1)
  docker restart "${CONTAINER}"
  echo "    已重启容器 ${CONTAINER}"
  exit 0
fi

echo "警告：未自动识别 GeoServer 运行方式，请手动重启（systemd / docker / 直接运行 war）" >&2

echo "==> 完成"
