#!/bin/bash
set -euo pipefail
DATA_DIR=${GEOSERVER_DATA_DIR:-/opt/geoserver/data_dir}
[[ -s "$DATA_DIR/global.xml" && -d "$DATA_DIR/security" ]] || { printf '%s\n' 'Restore complete GeoServer data before startup' >&2; exit 1; }
# Bypass Kartoza first-run scripts: restored users, roles, plugins and catalog are authoritative.
export JAVA_OPTS="${JAVA_OPTS:--Xms512m -Xmx2g} -Djava.awt.headless=true -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai -DGEOSERVER_DATA_DIR=$DATA_DIR -DGEOWEBCACHE_CACHE_DIR=$DATA_DIR/gwc -Dorg.geotools.referencing.forceXY=true -Djts.overlay=ng"
exec /usr/local/tomcat/bin/catalina.sh run
