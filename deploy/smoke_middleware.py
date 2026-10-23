#!/usr/bin/env python3
"""Opt-in Docker smoke tests using cached images, random ports and disposable data."""
import base64
import json
import os
from pathlib import Path
import subprocess
import tempfile
import time
import urllib.request
import uuid

ROOT = Path(__file__).resolve().parent


def docker(*args):
    return subprocess.check_output(['docker', *args], text=True).strip()


def port(name, target):
    return json.loads(docker('inspect', name))[0]['NetworkSettings']['Ports'][target][0]['HostPort']


def wait_until(probe, timeout=90):
    last = None
    for _ in range(timeout):
        try:
            if probe():
                return
        except Exception as error:
            last = error
        time.sleep(1)
    raise RuntimeError('Service did not become ready: ' + str(last))


def emqx():
    name = 'gis-mqtt-smoke-' + uuid.uuid4().hex[:8]
    with tempfile.TemporaryDirectory(prefix='gis-mqtt-smoke-') as directory:
        path = Path(directory)
        path.chmod(0o755)
        config = path / 'emqx.conf'
        config.write_text((ROOT / 'mqtt/emqx.conf').read_text())
        config.chmod(0o644)
        acl = path / 'gis-acl.conf'
        acl.write_text('{allow, {username, "gis_platform"}, all, ["#"]}.\n{deny, all}.\n')
        acl.chmod(0o644)
        docker('run', '-d', '--name', name, '--hostname', 'mqtt',
               '-p', '127.0.0.1::1883', '-p', '127.0.0.1::18083',
               '--tmpfs', '/opt/emqx/data:uid=1000,gid=1000,mode=750',
               '--tmpfs', '/opt/emqx/log:uid=1000,gid=1000,mode=750',
               '-v', f'{config}:/opt/emqx/etc/emqx.conf:ro',
               '-v', f'{acl}:/opt/emqx/etc/gis-acl.conf:ro',
               '-e', 'EMQX_NODE__NAME=emqx@mqtt', '-e', 'EMQX_NODE__COOKIE=SmokeCookie12345',
               '-e', 'EMQX_DASHBOARD__DEFAULT_USERNAME=admin',
               '-e', 'EMQX_DASHBOARD__DEFAULT_PASSWORD=SmokeAdmin12345', 'emqx:5.2.1')
        try:
            api, mqtt_port = port(name, '18083/tcp'), port(name, '1883/tcp')
            wait_until(lambda: urllib.request.urlopen('http://127.0.0.1:' + api + '/status', timeout=2).status == 200)
            env = dict(os.environ, MQTT_DASHBOARD_PORT=api, MQTT_TCP_PORT=mqtt_port,
                       MQTT_BIND_IP='127.0.0.1', MQTT_DASHBOARD_USERNAME='admin',
                       MQTT_DASHBOARD_PASSWORD='SmokeAdmin12345', MQTT_USERNAME='gis_platform',
                       MQTT_PASSWORD='SmokeMqtt12345')
            import socket
            with socket.create_connection(('127.0.0.1', int(mqtt_port)), timeout=3) as client:
                # MQTT 3.1.1 CONNECT with clean session and no username/password.
                payload = b'\x00\x04MQTT\x04\x02\x00\x0a\x00\x05probe'
                client.sendall(bytes([0x10, len(payload)]) + payload)
                response = client.makefile('rb').read(4)
                assert response != b'\x20\x02\x00\x00', 'Anonymous MQTT connection accepted'
            for _ in range(2):
                subprocess.run(['python3', str(ROOT / 'mqtt/bootstrap.py')], env=env, check=True)
            bad = dict(env, MQTT_PASSWORD='WrongPassword12345')
            result = subprocess.run(['python3', str(ROOT / 'mqtt/bootstrap.py')], env=bad, capture_output=True)
            assert result.returncode != 0, 'Wrong password accepted'
            print('PASS: EMQX authenticated bootstrap, repeat invocation and wrong-password rejection')
        except Exception:
            print(docker('logs', name)[-5000:])
            raise
        finally:
            docker('rm', '-f', name)


def tdengine():
    name = 'gis-taos-smoke-' + uuid.uuid4().hex[:8]
    docker('run', '-d', '--name', name, '--hostname', 'tdengine',
           '-p', '127.0.0.1::6041', '--tmpfs', '/var/lib/taos', '--tmpfs', '/var/log/taos',
           '-e', 'TAOS_FQDN=tdengine', '-e', 'TAOS_ROOT_PASSWORD=SmokeTaos12345',
           '-e', 'TAOS_DISABLE_KEEPER=1', '-e', 'TAOS_DISABLE_EXPLORER=1',
           os.environ.get('SMOKE_TDENGINE_IMAGE', 'tdengine/tdengine:3.3.6.13'))
    try:
        api = port(name, '6041/tcp')

        def query(sql, password='SmokeTaos12345'):
            req = urllib.request.Request('http://127.0.0.1:' + api + '/rest/sql', data=sql.encode(),
                headers={'Authorization': 'Basic ' + base64.b64encode(('root:' + password).encode()).decode()})
            with urllib.request.urlopen(req, timeout=3) as response:
                return json.load(response)

        wait_until(lambda: query('SELECT SERVER_VERSION()').get('code') == 0)
        wait_until(lambda: 'ready' in str(query('SELECT status FROM information_schema.ins_dnodes').get('data', [])))
        wait_until(lambda: query('CREATE DATABASE IF NOT EXISTS gis').get('code') == 0)
        result = query('CREATE STABLE IF NOT EXISTS gis.probe (ts TIMESTAMP, history_id BIGINT COMPOSITE KEY, val DOUBLE) TAGS(device_id BIGINT)')
        assert result.get('code') == 0, result
        rejected = False
        try:
            rejected = query('SELECT SERVER_VERSION()', 'taosdata').get('code') != 0
        except Exception:
            rejected = True
        assert rejected, 'Default password accepted'
        print('PASS: TDengine root password, adapter, database and COMPOSITE KEY schema')
    except Exception:
        print(docker('logs', name)[-5000:])
        raise
    finally:
        docker('rm', '-f', name)


def geoserver():
    name = 'gis-geoserver-smoke-' + uuid.uuid4().hex[:8]
    docker('run', '-d', '--platform', 'linux/amd64', '--name', name,
           '-p', '127.0.0.1::8080', '--tmpfs', '/opt/geoserver_data',
           '-e', 'GEOSERVER_ADMIN_USER=gisadmin', '-e', 'GEOSERVER_ADMIN_PASSWORD=SmokeGeo12345',
           '-e', 'SKIP_DEMO_DATA=true', '-e', 'RUN_UNPRIVILEGED=false',
           'nanda-gis-geoserver:2.28.2-fonts-v2')
    try:
        api = port(name, '8080/tcp')
        authorization = 'Basic ' + base64.b64encode(b'gisadmin:SmokeGeo12345').decode()
        def ready():
            req = urllib.request.Request('http://127.0.0.1:' + api + '/geoserver/rest/about/version.json',
                                         headers={'Authorization': authorization})
            with urllib.request.urlopen(req, timeout=3) as response:
                data = json.load(response)
                return 'about' in data
        wait_until(ready, timeout=180)
        fonts = docker('exec', name, 'fc-list', ':lang=zh', 'family')
        assert 'Noto' in fonts, fonts
        print('PASS: amd64 GeoServer startup, configured admin REST access, CJK fonts')
    except Exception:
        print(docker('logs', name)[-5000:])
        raise
    finally:
        docker('rm', '-f', name)


if __name__ == '__main__':
    import sys
    {'mqtt': emqx, 'tdengine': tdengine, 'geoserver': geoserver}[sys.argv[1]]()
