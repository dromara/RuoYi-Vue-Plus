#!/bin/bash
set -euo pipefail
if [ "${GEOSERVER_PRESERVE_SECURITY:-false}" = true ]; then
    data_dir=${GEOSERVER_DATA_DIR:-/opt/geoserver_data}
    [ -s "$data_dir/global.xml" ] && [ -d "$data_dir/security" ] || {
        printf '%s\n' 'Refusing preserve-security startup without a restored GeoServer catalog.' >&2
        exit 1
    }
    unset GEOSERVER_ADMIN_USER GEOSERVER_ADMIN_PASSWORD GEOSERVER_ADMIN_USER_FILE GEOSERVER_ADMIN_PASSWORD_FILE
fi
exec bash /opt/startup.sh
