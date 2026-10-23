#!/usr/bin/env python3
"""Apply the verified 171/124 runtime contract to an assembled bundle."""
from pathlib import Path
import json
import sys


def align(root):
    compose = root / 'deploy/docker-compose.yml'
    text = compose.read_text()
    text = text.replace('    platform: linux/amd64\n', '    platform: linux/amd64\n    pull_policy: never\n')
    text = text.replace('    hostname: ${TDENGINE_FQDN:-tdengine}\n',
        '    hostname: ${TDENGINE_FQDN:-tdengine}\n    entrypoint: ["/usr/bin/tini", "--", "/bin/bash", "/gis-runtime/tdengine.sh"]\n    stop_grace_period: 120s\n')
    text = text.replace('      - ${DATA_ROOT:-/data/nanda-gis}/tdengine/log:/var/log/taos\n',
        '      - ${DATA_ROOT:-/data/nanda-gis}/tdengine/log:/var/log/taos\n      - ${RUNTIME_ROOT}/runtime/tdengine.sh:/gis-runtime/tdengine.sh:ro\n')
    text = text.replace('    image: ${TDENGINE_IMAGE:-tdengine/tdengine:3.3.6.13}',
                        '    image: ${TDENGINE_IMAGE:-tdengine/tsdb:latest}')
    text = text.replace('    image: ${GEOSERVER_IMAGE:-nanda-gis-geoserver:2.28.2-fonts-v2}',
        '    image: ${GEOSERVER_IMAGE:-nanda-gis-geoserver-export:124-20261023-150004}\n    entrypoint: ["/bin/bash", "/gis-runtime/geoserver.sh"]\n    stop_grace_period: 120s')
    text = text.replace('      - ${DATA_ROOT:-/data/nanda-gis}/geoserver/data:${GEOSERVER_DATA_DIR:-/opt/geoserver_data}',
        '      - ${DATA_ROOT:-/data/nanda-gis}/geoserver/data:${GEOSERVER_DATA_DIR:-/opt/geoserver/data_dir}\n'
        '      - ${DATA_ROOT:-/data/nanda-gis}/geoserver/upload-gis:/uav/resource/upload/000000/gis\n'
        '      - ${DATA_ROOT:-/data/nanda-gis}/geoserver/uav-gis:/data/uav-gis\n'
        '      - ${RUNTIME_ROOT}/runtime/geoserver.sh:/gis-runtime/geoserver.sh:ro')
    compose.write_text(text)
    manifest = json.loads((root / 'data/manifest.json').read_text())
    paths = {'mysql-data': '/data/nanda-gis/mysql/data', 'tdengine-data': '/data/nanda-gis/tdengine/data',
             'geoserver-data': '/data/nanda-gis/geoserver/data',
             'geoserver-upload-gis': '/data/nanda-gis/geoserver/upload-gis',
             'geoserver-uav-gis': '/data/nanda-gis/geoserver/uav-gis'}
    target = {'schema': 1, 'external_writers_fenced': True, 'geoserver_catalog_reviewed': True, 'writers': [], 'services': {}}
    for service, record in manifest['services'].items():
        item = {'kind': 'docker', 'name': 'nanda-gis-' + service + '-1', 'version': record['version'],
                'storage_reviewed': True, 'paths': [{'id': p['id'], 'host': paths[p['id']], 'runtime': p['runtime']}
                                                  for p in record['archives']]}
        if service == 'mysql':
            item.update(standalone=True, lower_case_table_names=record['lower_case_table_names'])
        if service == 'tdengine':
            item.update(single_node=True, endpoint=record['endpoint'])
        target['services'][service] = item
    (root / 'migration.target.json').write_text(json.dumps(target, indent=2) + '\n')


if __name__ == '__main__':
    align(Path(sys.argv[1]).resolve())
