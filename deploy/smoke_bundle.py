#!/usr/bin/env python3
"""Exercise real prebuilt bundle against cloned data on isolated local Docker network."""
import importlib.util
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import time
import uuid


def main():
    package = Path(sys.argv[1]).resolve()
    work = Path(sys.argv[2]).resolve()
    work.mkdir(mode=0o700)
    spec = importlib.util.spec_from_file_location('bundle', package / 'deploy/bundle.py')
    helper = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(helper)
    project = 'gis-bundle-smoke-' + uuid.uuid4().hex[:8]
    settings = helper.read_env(package / 'deploy/deploy.env')
    settings.update(APP_NAME=project, DATA_ROOT=str(work), RUNTIME_ROOT=str(package / 'deploy'),
                    RELEASE_PATH=str(package / 'deploy'), WEB_HTTP_PORT='18090', WEB_HTTPS_PORT='18490',
                    SERVER_HTTP_PORT='18091', HJ212_TCP_PORT='19021', MINIO_API_PORT='19000',
                    MINIO_CONSOLE_PORT='19001', TDENGINE_HTTP_PORT='16041', GEOSERVER_HTTP_PORT='18092',
                    MQTT_TCP_PORT='11893', MQTT_DASHBOARD_PORT='18093')
    locations = {'mysql-data': 'mysql/data', 'tdengine-data': 'tdengine/data', 'geoserver-data': 'geoserver/data',
                 'geoserver-upload-gis': 'geoserver/upload-gis', 'geoserver-uav-gis': 'geoserver/uav-gis'}
    manifest = json.loads((package / 'data/manifest.json').read_text())
    for service in manifest['services'].values():
        for archive in service['archives']:
            target = work / locations[archive['id']]
            target.mkdir(parents=True)
            subprocess.run(['tar', '-xf', str(package / 'data' / archive['file']), '-C', str(target)], check=True)
    for name in ['redis/data', 'redis/conf', 'minio/data', 'mqtt/data', 'mqtt/log', 'mqtt/conf',
                 'tdengine/log', 'server/logs', 'server/temp', 'nginx/cert']:
        (work / name).mkdir(parents=True, exist_ok=True)
    shutil.copy2(package / 'deploy/redis/redis.conf.tpl', work / 'redis/conf/redis.conf')
    shutil.copy2(package / 'deploy/mqtt/emqx.conf', work / 'mqtt/conf/emqx.conf')
    (work / 'mqtt/conf/gis-acl.conf').write_text('{allow, {username, "gis_platform"}, all, ["#"]}.\n{deny, all}.\n')
    for path in work.rglob('*'):
        if path.is_dir():
            path.chmod(path.stat().st_mode | 0o755)
    # Host shared filesystem permissions differ from native Ubuntu; only disposable dirs are relaxed.
    for name in ['mqtt/data', 'mqtt/log']:
        (work / name).chmod(0o777)
    env = dict(os.environ, **settings)
    compose = ['docker', 'compose', '-p', project, '--env-file', '/dev/null', '-f', str(package / 'deploy/docker-compose.yml'), '--profile', 'infra']
    # Local loopback-only port mappings and read-only source artifacts; application starts only against clones.
    override = work / 'smoke-override.yml'
    override.write_text('networks:\n  default:\n    internal: true\nservices:\n  server:\n    environment:\n      GIS_DEVICE_PULL_SCHEDULER_ENABLED: "false"\n      GIS_WATER_QUALITY_WARNING_THRESHOLD_REFRESH_ENABLED: "false"\n      GIS_WATER_QUALITY_WARNING_EVALUATION_ENABLED: "false"\n  nginx:\n    volumes:\n      - ' + str(package / 'web') + ':/usr/share/nginx/html:ro\n')
    compose += ['-f', str(override)]
    def run(*args, **kwargs):
        return subprocess.run(compose + list(args), env=env, check=True, **kwargs)
    try:
        run('up', '-d', '--pull', 'never', '--wait', '--wait-timeout', '600', 'mysql', 'tdengine', 'geoserver', 'redis', 'minio', 'mqtt')
        subprocess.run(['python3', str(package / 'deploy/mqtt/bootstrap.py')], env=env, check=True)
        run('up', '-d', '--no-deps', '--pull', 'never', 'server')
        import urllib.request
        import base64
        auth = base64.b64encode((settings['MONITOR_USERNAME'] + ':' + settings['MONITOR_PASSWORD']).encode()).decode()
        for _ in range(120):
            try:
                req = urllib.request.Request('http://127.0.0.1:18091/actuator/health', headers={'Authorization': 'Basic ' + auth})
                with urllib.request.urlopen(req, timeout=5) as result:
                    if json.load(result).get('status') == 'UP':
                        break
            except Exception:
                pass
            time.sleep(5)
        else:
            raise RuntimeError('Backend health failed')
        run('up', '-d', '--no-deps', '--pull', 'never', 'nginx')
        for _ in range(30):
            try:
                with urllib.request.urlopen('http://127.0.0.1:18090/index.html', timeout=5) as result:
                    if result.status == 200:
                        break
            except Exception:
                pass
            time.sleep(1)
        else:
            raise RuntimeError('Frontend check failed')
        with urllib.request.urlopen('http://127.0.0.1:18090/wmsUrl?SERVICE=WMS&REQUEST=GetCapabilities', timeout=30) as result:
            assert b'WMS' in result.read(), 'WMS proxy failed'
        print('PASS: all eight offline amd64 services, cloned data recovery, backend health, frontend static and WMS proxy')
    finally:
        subprocess.run(compose + ['logs', '--tail=80', 'server'], env=env)
        subprocess.run(compose + ['down'], env=env, check=False)


if __name__ == '__main__':
    main()
