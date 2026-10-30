#!/usr/bin/env python3
"""Deployment behavior tests; Docker and root operations are replaced at the boundary."""
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest

SCRIPT = Path(__file__).with_name('deploy.sh')


class DeploymentTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory(prefix='gis-deploy-test-')
        self.root = Path(self.temp.name)
        self.lib = self.root / 'functions.sh'
        source = SCRIPT.read_text()
        self.lib.write_text(source.rsplit('main "$@"', 1)[0])
        self.env = self.root / 'deploy.env'
        self.env.write_text('DB_PASSWORD=example-safe-password\nREDIS_PASSWORD=redis-safe-password\n')
        self.env.chmod(0o600)

    def tearDown(self):
        self.temp.cleanup()

    def run_shell(self, code):
        env = dict(os.environ, TEST_ROOT=str(self.root), TEST_ENV=str(self.env))
        return subprocess.run(
            ['bash', '-c', '. "$1"; ENV_FILE="$TEST_ENV"; ' + code, 'test', str(self.lib)],
            env=env, text=True, capture_output=True, timeout=15)

    def test_default_data_root_uses_large_production_disk(self):
        result = self.run_shell('load_env; printf "%s" "$DATA_ROOT"')
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stdout, '/data/nanda-gis')

    def test_restored_data_keeps_legacy_accounts_without_initial_reset(self):
        import re
        template = (SCRIPT.parent / 'deploy.env.example').read_text()
        template = re.sub(r'CHANGE_ME[A-Z0-9_]*', 'SafeProductionSecret_12345678901234567890', template)
        template = template.replace('DATA_RESTORED=false', 'DATA_RESTORED=true')
        template = template.replace('GEOSERVER_PRESERVE_SECURITY=false', 'GEOSERVER_PRESERVE_SECURITY=true')
        template = template.replace('DB_USERNAME=nanda', 'DB_USERNAME=root')
        self.env.write_text(template)
        result = self.run_shell('''
            load_env
            validate_identity() { :; }; stat() { printf '600\\n'; }
            DB_PASSWORD=oldpass; MYSQL_ROOT_PASSWORD=oldpass
            TDENGINE_PASSWORD=oldtaos; GEOSERVER_PASSWORD=oldgeo
            validate_config
            printf '%s' "$TDENGINE_INIT_PASSWORD"
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stdout, 'taosdata')

    def test_rejects_environment_control_key(self):
        self.env.write_text('PATH=/tmp/untrusted\n')
        result = self.run_shell('load_env_file')
        self.assertNotEqual(result.returncode, 0, result.stdout)

    def test_reads_literals_without_execution(self):
        self.env.write_text("DB_PASSWORD='a$missing#x&y'\nJAVA_OPTS=\"-Xms2g -Xmx2g\"\n")
        result = self.run_shell('load_env_file; printf "%s\\n%s\\n" "$DB_PASSWORD" "$JAVA_OPTS"')
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stdout, 'a$missing#x&y\n-Xms2g -Xmx2g\n')

    def test_rejects_traversal_tag(self):
        result = self.run_shell('validate_tag ../escape')
        self.assertNotEqual(result.returncode, 0)
        self.assertNotIn('command not found', result.stderr)

    def test_no_success_after_compose_failure(self):
        result = self.run_shell('''
            load_env
            DATA_ROOT="$TEST_ROOT/data"; RELEASE_DIR="$DATA_ROOT/releases"
            mkdir -p "$RELEASE_DIR/v1/web"
            printf html > "$RELEASE_DIR/v1/web/index.html"
            RELEASE_PATH="$RELEASE_DIR/v1"
            WITH_INFRA=0
            select_release() { :; }
            compose() { return 23; }
            wait_for_services() { return 0; }
            if start_version v1; then printf FALSE_SUCCESS; else exit 23; fi
        ''')
        self.assertNotEqual(result.returncode, 0, result.stdout)
        self.assertNotIn('FALSE_SUCCESS', result.stdout)

    def test_backend_failure_cannot_be_hidden_by_frontend(self):
        result = self.run_shell('''
            load_env
            wait_for_url() { case "$2" in *actuator*) return 1;; *) return 0;; esac; }
            if wait_for_services; then printf FALSE_SUCCESS; else exit 1; fi
        ''')
        self.assertNotEqual(result.returncode, 0, result.stdout)

    def test_health_rejects_http200_auth_error(self):
        result = self.run_shell('''
            MONITOR_USERNAME=health; MONITOR_PASSWORD=secret
            curl() { printf '{"code":401,"msg":"unauthorized"}'; }
            wait_for_url backend http://127.0.0.1/actuator/health 0
        ''')
        self.assertNotEqual(result.returncode, 0)

    def test_health_requires_root_status_up(self):
        result = self.run_shell('''
            MONITOR_USERNAME=health; MONITOR_PASSWORD=secret
            curl() { printf '{"status":"DOWN","components":{"db":{"status":"UP"}}}'; }
            wait_for_url backend http://127.0.0.1/actuator/health 0
        ''')
        self.assertNotEqual(result.returncode, 0)

    def test_health_accepts_up(self):
        result = self.run_shell('''
            MONITOR_USERNAME=health; MONITOR_PASSWORD=secret
            curl() { printf '{"status":"UP"}'; }
            wait_for_url backend http://127.0.0.1/actuator/health 0
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)

    def test_records_new_tag_without_global_variable_clobber(self):
        result = self.run_shell('''
            STATE_DIR="$TEST_ROOT/state"; mkdir -p "$STATE_DIR"
            CURRENT_TAG_FILE="$STATE_DIR/current-tag"; PREVIOUS_TAG_FILE="$STATE_DIR/previous-tag"
            PENDING_TAG_FILE="$STATE_DIR/pending-tag"; FAILED_TAG_FILE="$STATE_DIR/failed-tag"
            printf 'versionA\\n' > "$CURRENT_TAG_FILE"
            record_successful_release versionB
            printf '%s/%s' "$(read_state_tag "$CURRENT_TAG_FILE")" "$(read_state_tag "$PREVIOUS_TAG_FILE")"
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stdout, 'versionB/versionA')

    def test_existing_release_is_never_overwritten(self):
        result = self.run_shell('''
            load_env
            RELEASE_DIR="$TEST_ROOT/releases"; WEB_DIR="$TEST_ROOT/web"
            mkdir -p "$RELEASE_DIR/v1/web" "$WEB_DIR/dist"
            printf original > "$RELEASE_DIR/v1/web/index.html"
            printf replacement > "$WEB_DIR/dist/index.html"
            stage_frontend_release v1
        ''')
        self.assertNotEqual(result.returncode, 0)
        self.assertEqual((self.root / 'releases/v1/web/index.html').read_text(), 'original')

    def test_no_arguments_shows_help(self):
        result = subprocess.run(['sh', str(SCRIPT)], text=True, capture_output=True, timeout=5)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn('用法', result.stdout)
        self.assertIn('health', result.stdout)
        self.assertIn('monitor-install', result.stdout)

    def prepare_release(self, tag):
        directory = self.root / 'data/releases' / tag
        for name in ('web', 'config'):
            (directory / name).mkdir(parents=True, exist_ok=True)
        (directory / 'ready').touch()
        (directory / 'web/index.html').write_text('release ' + tag)
        (directory / 'docker-compose.yml').write_text('services: {}\n')
        (directory / 'deploy.env').write_text(
            f'APP_NAME=nanda-gis\nDATA_ROOT={self.root}/data\nWITH_INFRA=0\n'
            'MONITOR_USERNAME=health\nMONITOR_PASSWORD=health-password\n'
            'APP_IMAGE=nanda-gis-server\nDB_PASSWORD=prod$literal&pass\n')
        return directory

    def test_publish_syncs_web_into_host_html_mount(self):
        self.prepare_release('v1')
        self.prepare_release('v2')
        state = self.root / 'data/.nanda-gis-deploy'
        state.mkdir()
        self.env.write_text(f'APP_NAME=nanda-gis\nDATA_ROOT={self.root}/data\nWITH_INFRA=0\n')
        result = self.run_shell('''
            load_env
            compose() { return 0; }; docker() { return 0; }
            wait_for_url() { return 0; }; wait_for_services() { return 0; }
            publish v1
            publish v2
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        html = self.root / 'data/nginx/html'
        self.assertEqual((html / 'index.html').read_text(), 'release v2')
        self.assertFalse((self.root / 'data/releases/v1/nginx').exists())
        self.assertFalse(html.with_name('html.next').exists())
        self.assertFalse(html.with_name('html.prev').exists())

    def test_nginx_conf_render_injects_or_strips_m7s_block(self):
        result = self.run_shell(f'''
            SCRIPT_DIR='{SCRIPT.parent}'
            M7S_HTTP_TARGET=http://192.168.8.42:8010
            render_nginx_conf
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn('proxy_pass http://192.168.8.42:8010;', result.stdout)
        self.assertNotIn('http://127.0.0.1:8010', result.stdout)
        result = self.run_shell(f'''
            SCRIPT_DIR='{SCRIPT.parent}'
            M7S_HTTP_TARGET=
            render_nginx_conf
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertNotIn('/flv/', result.stdout)
        self.assertNotIn('index/api/webrtc', result.stdout)
        self.assertNotIn('M7S 流媒体转发', result.stdout)
        self.assertIn('gzip on;', result.stdout)

    def test_nginx_conf_render_rejects_missing_marker(self):
        stub = self.root / 'nginx' / 'nginx.conf'
        stub.parent.mkdir(parents=True, exist_ok=True)
        stub.write_text('events {}\n')
        result = self.run_shell(f'''
            SCRIPT_DIR='{self.root}'
            render_nginx_conf
        ''')
        self.assertNotEqual(result.returncode, 0)
        self.assertIn('M7S', result.stderr)

    def test_publish_records_actual_release_and_failed_deploy_preserves_it(self):
        self.prepare_release('v1')
        self.prepare_release('v2')
        state = self.root / 'data/.nanda-gis-deploy'
        state.mkdir()
        self.env.write_text(f'APP_NAME=nanda-gis\nDATA_ROOT={self.root}/data\nWITH_INFRA=0\n')
        result = self.run_shell('''
            load_env
            compose() { return 0; }
            docker() { return 0; }
            wait_for_services() { return 0; }
            wait_for_url() { return 0; }
            publish v1
            compose() { return 23; }
            publish v2
        ''')
        self.assertNotEqual(result.returncode, 0, result.stdout)
        self.assertEqual((state / 'current-tag').read_text(), 'v1\n')
        self.assertEqual((state / 'failed-tag').read_text(), 'v2\n')
        self.assertFalse((state / 'previous-tag').exists())

    def test_successful_publish_advances_previous_version(self):
        self.prepare_release('v1')
        self.prepare_release('v2')
        state = self.root / 'data/.nanda-gis-deploy'
        state.mkdir()
        self.env.write_text(f'APP_NAME=nanda-gis\nDATA_ROOT={self.root}/data\nWITH_INFRA=0\n')
        result = self.run_shell('''
            load_env
            compose() { return 0; }; docker() { return 0; }
            wait_for_url() { return 0; }; wait_for_services() { return 0; }
            publish v1
            publish v2
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual((state / 'current-tag').read_text(), 'v2\n')
        self.assertEqual((state / 'previous-tag').read_text(), 'v1\n')
        self.assertFalse((state / 'failed-tag').exists())

    def test_failed_publish_rolls_back_to_last_good_not_older(self):
        self.prepare_release('v1')
        self.prepare_release('v2')
        self.prepare_release('v3')
        state = self.root / 'data/.nanda-gis-deploy'
        state.mkdir()
        (state / 'current-tag').write_text('v2\n')
        (state / 'previous-tag').write_text('v1\n')
        (state / 'failed-tag').write_text('v3\n')
        self.env.write_text(f'APP_NAME=nanda-gis\nDATA_ROOT={self.root}/data\nWITH_INFRA=0\n')
        result = self.run_shell('''
            id() { printf '0\\n'; }; check_platform() { :; }; validate_identity() { :; }
            require_docker() { :; }; prepare_runtime() { :; }
            compose() { return 0; }; docker() { return 0; }
            wait_for_url() { return 0; }; wait_for_services() { return 0; }
            root_main rollback
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual((state / 'current-tag').read_text(), 'v2\n')
        self.assertEqual((state / 'previous-tag').read_text(), 'v1\n')
        self.assertFalse((state / 'failed-tag').exists())

    def test_compose_receives_literal_secrets_without_second_expansion(self):
        if not shutil.which('docker'):
            self.skipTest('docker CLI unavailable')
        self.env.write_text(
            f'DATA_ROOT={self.root}/data\nWITH_INFRA=0\nDB_PASSWORD=\'a$MISSING#x&y\'\n'
            'JAVA_OPTS="-Xms2g -Xmx2g"\n')
        result = self.run_shell(f'''
            SCRIPT_DIR='{SCRIPT.parent}'
            COMPOSE_FILE="$SCRIPT_DIR/docker-compose.yml"
            load_env
            compose config --format json
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        import json
        config = json.loads(result.stdout)
        environment = config['services']['server']['environment']
        # Compose escapes dollars when serializing reusable config, not in container values.
        self.assertEqual(environment['DB_PASSWORD'].replace('$$', '$'), 'a$MISSING#x&y')
        self.assertEqual(environment['JAVA_OPTS'], '-Xms2g -Xmx2g')
        self.assertEqual(environment['SPRING_PROFILES_ACTIVE'], 'prod')
        self.assertNotIn('mysql', config['services'])

    def test_root_handoff_preserves_spaces_quotes_and_tag(self):
        destination = self.root / "source files' quote"
        destination.mkdir()
        received = self.root / 'received.txt'
        script = destination / 'probe.sh'
        script.write_text('#!/bin/bash\nprintf "%s\\n" "$DEPLOY_ENV_FILE" "$@" > "$TEST_ROOT/received.txt"\n')
        result = self.run_shell('''
            SCRIPT_PATH="$TEST_ROOT/source files' quote/probe.sh"
            ENV_FILE="$TEST_ROOT/env files' quote.env"
            id() { printf '1000\\n'; }
            su() {
                [ "$1" = - ] && [ "$2" = root ] && [ "$3" = -s ] && [ "$4" = /bin/bash ] && [ "$5" = -c ] || return 90
                /bin/bash -c "$6"
            }
            run_as_root deploy v123
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(received.read_text().splitlines(),
                         [str(self.root / "env files' quote.env"), '__root', 'deploy', 'v123'])

    def test_missing_backend_health_fails_real_start_sequence(self):
        result = self.run_shell('''
            load_env
            WITH_INFRA=0
            RELEASE_DIR="$TEST_ROOT/releases"; RELEASE_PATH="$RELEASE_DIR/v1"
            mkdir -p "$RELEASE_PATH/web"; printf html > "$RELEASE_PATH/web/index.html"
            DATA_ROOT="$TEST_ROOT/data"
            select_release() { :; }; compose() { return 0; }
            wait_for_url() { return 1; }
            wait_for_services() { return 0; }
            if start_version v1; then exit 0; else exit 23; fi
        ''')
        self.assertEqual(result.returncode, 23, result.stderr)

    def test_configuration_snapshot_does_not_follow_later_env_edits(self):
        self.prepare_release('v1')
        self.env.write_text(f'APP_NAME=nanda-gis\nDATA_ROOT={self.root}/data\nDB_PASSWORD=later-change\n')
        result = self.run_shell('''
            load_env
            select_release v1
            printf '%s/%s' "$DB_PASSWORD" "$IMAGE_TAG"
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stdout, 'prod$literal&pass/v1')

    def test_infra_mode_contains_all_gis_middleware(self):
        if not shutil.which('docker'):
            self.skipTest('docker CLI unavailable')
        self.env.write_text(f'DATA_ROOT={self.root}/data\nWITH_INFRA=1\n')
        result = self.run_shell(f'''
            SCRIPT_DIR='{SCRIPT.parent}'
            COMPOSE_FILE="$SCRIPT_DIR/docker-compose.yml"
            load_env
            compose config --format json
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        import json
        services = json.loads(result.stdout)['services']
        self.assertTrue({'mysql', 'redis', 'minio', 'tdengine', 'geoserver', 'mqtt', 'server', 'nginx'} <= set(services))
        for name in ('tdengine', 'geoserver', 'mqtt'):
            self.assertIn('healthcheck', services[name])
            self.assertTrue(services[name]['volumes'])
        for name in ('redis', 'server', 'nginx'):
            self.assertIn('healthcheck', services[name])
        self.assertIn('aof_last_write_status', str(services['redis']['healthcheck']))
        self.assertEqual(services['server']['environment']['MQTT_HOST'], 'mqtt')
        self.assertEqual(services['server']['environment']['GEOSERVER_URL'], 'http://geoserver:8080/geoserver')

    def test_nginx_publishes_extra_entry_port_and_host_managed_mounts(self):
        if not shutil.which('docker'):
            self.skipTest('docker CLI unavailable')
        self.env.write_text(f'DATA_ROOT={self.root}/data\nWITH_INFRA=1\n')
        result = self.run_shell(f'''
            SCRIPT_DIR='{SCRIPT.parent}'
            COMPOSE_FILE="$SCRIPT_DIR/docker-compose.yml"
            load_env
            compose config --format json
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        import json
        nginx = json.loads(result.stdout)['services']['nginx']
        published = {(str(item['published']), str(item['target'])) for item in nginx['ports']}
        self.assertIn(('80', '80'), published)
        self.assertIn(('9090', '80'), published)
        self.assertNotIn(('443', '443'), published)
        sources = {item['source'] for item in nginx['volumes']}
        self.assertIn(f'{self.root}/data/nginx/conf/nginx.conf', sources)
        self.assertIn(f'{self.root}/data/nginx/html', sources)
        self.assertIn(f'{self.root}/data/nginx/cert', sources)
        self.assertFalse(any('releases' in source for source in sources))

    def test_external_mode_does_not_start_local_gis_services(self):
        result = self.run_shell('''
            load_env
            WITH_INFRA=0
            compose() { printf 'UNEXPECTED_COMPOSE_CALL'; return 90; }
            start_infra
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertNotIn('UNEXPECTED', result.stdout)

    def test_new_config_accepts_middleware_settings(self):
        self.env.write_text('TDENGINE_IMAGE=tdengine/tdengine:3.3.6.13\nTDENGINE_PASSWORD=SafePass_12345678\n'
                            'GEOSERVER_BASE_IMAGE=docker.osgeo.org/geoserver:2.28.2\n'
                            'MQTT_IMAGE=emqx:5.2.1\nMQTT_DASHBOARD_PASSWORD=SafeAdmin_12345678\n')
        result = self.run_shell('load_env; printf "%s" "$TDENGINE_PASSWORD"')
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stdout, 'SafePass_12345678')

    def test_production_template_accepts_safe_middleware_values(self):
        import re
        template = (SCRIPT.parent / 'deploy.env.example').read_text()
        template = re.sub(r'CHANGE_ME[A-Z0-9_]*', 'SafeProductionSecret_12345678901234567890', template)
        self.env.write_text(template)
        result = self.run_shell('''
            load_env
            validate_identity() { :; }
            stat() { printf '600\\n'; }
            validate_config
        ''')
        self.assertEqual(result.returncode, 0, result.stderr)

    def test_internal_tdengine_rejects_sql_delimiter_password(self):
        import re
        template = (SCRIPT.parent / 'deploy.env.example').read_text()
        template = re.sub(r'CHANGE_ME[A-Z0-9_]*', 'SafeProductionSecret_12345678901234567890', template)
        self.env.write_text(template)
        result = self.run_shell('''
            load_env
            validate_identity() { :; }; stat() { printf '600\\n'; }
            TDENGINE_PASSWORD="unsafe'password123456"
            validate_config
        ''')
        self.assertNotEqual(result.returncode, 0)
        self.assertIn('TDengine', result.stderr)

    def test_nginx_routes_map_queries_and_blocks_management(self):
        if not shutil.which('nginx'):
            self.skipTest('local nginx unavailable')
        import http.server
        import socket
        import threading
        import urllib.request
        import urllib.error
        import time
        seen = []

        class Handler(http.server.BaseHTTPRequestHandler):
            def do_GET(self):
                seen.append(self.path)
                self.send_response(200)
                self.end_headers()
                self.wfile.write(b'MAP_RESPONSE')

            def log_message(self, *args):
                pass

        upstream = http.server.HTTPServer(('127.0.0.1', 0), Handler)
        thread = threading.Thread(target=upstream.serve_forever, daemon=True)
        thread.start()
        with socket.socket() as socket_probe:
            socket_probe.bind(('127.0.0.1', 0))
            listen_port = socket_probe.getsockname()[1]
        config = (SCRIPT.parent / 'nginx/nginx.conf').read_text()
        config = config.replace('include       mime.types;', '')
        config = config.replace('/var/run/nginx.pid', str(self.root / 'nginx.pid'))
        config = config.replace('listen       80;', f'listen 127.0.0.1:{listen_port};')
        config = config.replace('server server:8080;', f'server 127.0.0.1:{upstream.server_port};')
        config = config.replace('http://geoserver:8080/geoserver', f'http://127.0.0.1:{upstream.server_port}/geoserver')
        # 本地无 Docker DNS，把其余上游统一指向本地桩服务，避免 nginx 启动时解析失败
        config = config.replace('http://minio:9000', f'http://127.0.0.1:{upstream.server_port}')
        config = config.replace('http://minio:9001', f'http://127.0.0.1:{upstream.server_port}')
        config = config.replace('http://mqtt:18083', f'http://127.0.0.1:{upstream.server_port}')
        config = 'daemon off;\n' + config
        path = self.root / 'nginx.conf'
        path.write_text(config)
        process = subprocess.Popen(['nginx', '-p', str(self.root) + '/', '-c', str(path)],
                                   stdout=subprocess.DEVNULL, stderr=subprocess.PIPE)
        try:
            base = f'http://127.0.0.1:{listen_port}'
            for attempt in range(30):
                try:
                    with urllib.request.urlopen(base + '/wmsUrl?LAYERS=nandaGIS%3Ariver&SERVICE=WMS', timeout=1) as response:
                        self.assertEqual(response.read(), b'MAP_RESPONSE')
                    break
                except OSError:
                    if process.poll() is not None:
                        self.fail(process.stderr.read().decode())
                    time.sleep(0.1)
            else:
                self.fail('Nginx did not start')
            self.assertIn('/geoserver/gwc/service/wms?LAYERS=nandaGIS%3Ariver&SERVICE=WMS', seen)
            with urllib.request.urlopen(base + '/geoserver/wms?request=GetMap', timeout=2) as response:
                self.assertEqual(response.read(), b'MAP_RESPONSE')
            self.assertIn('/geoserver/wms?request=GetMap', seen)
            with self.assertRaises(urllib.error.HTTPError) as denied:
                urllib.request.urlopen(base + '/geoserver/rest/workspaces', timeout=2)
            self.assertEqual(denied.exception.code, 403)
        finally:
            process.terminate()
            process.communicate(timeout=5)
            upstream.shutdown()
            upstream.server_close()

    def test_status_does_not_initialize_or_overwrite(self):
        result = self.run_shell('''
            id() { printf '0\\n'; }
            load_env() {
                STATE_DIR="$TEST_ROOT/state"; CURRENT_TAG_FILE="$STATE_DIR/current-tag"
                PREVIOUS_TAG_FILE="$STATE_DIR/previous-tag"; PENDING_TAG_FILE="$STATE_DIR/pending-tag"
                IMAGE_TAG=; DATA_ROOT="$TEST_ROOT/data"; RELEASE_DIR="$DATA_ROOT/releases"
                FAILED_TAG_FILE="$STATE_DIR/failed-tag"; WITH_INFRA=0
            }
            validate_identity() { :; }; check_platform() { :; }; require_docker() { :; }
            install_docker() { printf MUTATED; }; prepare_runtime() { printf MUTATED; }
            compose() { :; }
            root_main status
        ''')
        self.assertNotIn('MUTATED', result.stdout)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertFalse((self.root / 'data').exists())


if __name__ == '__main__':
    unittest.main(verbosity=2)
