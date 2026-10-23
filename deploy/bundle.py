#!/usr/bin/env python3
"""Install an immutable application/data/image bundle; no builds on the target."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import fcntl


def require(condition, message):
    if not condition:
        raise ValueError(message)


def digest(path):
    value = hashlib.sha256()
    with path.open('rb') as stream:
        for chunk in iter(lambda: stream.read(16 * 1024 * 1024), b''):
            value.update(chunk)
    return value.hexdigest()


def write_checksums(root):
    records = {}
    for path in sorted(root.rglob('*')):
        require(not path.is_symlink(), 'Package must not contain symlinks')
        if path.is_file() and path.name != 'checksums.json':
            records[str(path.relative_to(root))] = digest(path)
    (root / 'checksums.json').write_text(json.dumps(records, indent=2) + '\n')


def verify_checksums(root):
    for name, expected in json.loads((root / 'checksums.json').read_text()).items():
        path = root / name
        require(not Path(name).is_absolute() and '..' not in Path(name).parts, 'Invalid checksum path')
        require(path.is_file() and not path.is_symlink(), 'Missing or linked artifact: ' + name)
        require(digest(path) == expected, 'Artifact checksum mismatch: ' + name)


def write_env(path, values):
    lines = []
    for key, value in values.items():
        value = str(value)
        require(re.fullmatch('[A-Z][A-Z0-9_]*', key), 'Invalid environment key')
        require('\n' not in value and '\r' not in value, 'Multiline configuration unsupported')
        # deploy.sh reads quoted values literally without shell expansion.
        lines.append(key + "='" + value + "'")
    path.write_text('\n'.join(lines) + '\n')
    path.chmod(0o600)


def read_env(path):
    result = {}
    for line in path.read_text().splitlines():
        if not line.strip() or line.lstrip().startswith('#'):
            continue
        key, value = line.split('=', 1)
        if len(value) >= 2 and value[0] == value[-1] and value[0] in "\"'":
            value = value[1:-1]
        result[key] = value
    return result


def check_target(env, root, project):
    require(env.get('DATA_ROOT') == root and env.get('APP_NAME') == project,
            'Package target identity differs; do not redirect an existing migration bundle')


def check_image(expected, actual):
    require(actual['Architecture'] == 'amd64', 'Image is not amd64: ' + expected['tag'])
    require(actual['Id'] == expected['id'], 'Image ID mismatch: ' + expected['tag'])


def command(*args, env=None, capture=False):
    result = subprocess.run(args, env=env, text=True, capture_output=capture)
    if result.returncode:
        raise RuntimeError(f'{args[0]} failed with exit code {result.returncode}')
    return result.stdout if capture else ''


def install(root, args):
    require(sys.platform == 'linux' and os.geteuid() == 0, 'Use install.sh on Ubuntu 24.04 with su/root')
    require(args.confirm_overwrite == 'OVERWRITE-TARGET' and args.accept_original_accounts,
            'Explicit overwrite and original-account acknowledgements required')
    require(args.external_writers_stopped, 'Confirm external writers stopped before data replacement')
    require(Path('/data').is_mount() or args.allow_data_on_rootfs,
            '/data is not a mount point; mount production data disk first (or explicitly --allow-data-on-rootfs)')
    print('Verifying package SHA256 (large database archives may take several minutes)...', flush=True)
    verify_checksums(root)
    manifest = json.loads((root / 'package.json').read_text())
    env = read_env(root / 'deploy/deploy.env')
    data_root, project = manifest['dataRoot'], manifest['project']
    check_target(env, data_root, project)
    target = Path(data_root)
    require(root != target and target not in root.parents, 'Extract package outside DATA_ROOT')
    require(str(target.resolve()) == data_root, 'DATA_ROOT must not contain symlinks')
    # A separate installer lock avoids conflict with deploy.sh and migration.py locks.
    with open('/run/lock/nanda-gis-bundle.lock', 'a') as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        loaded_env = dict(os.environ, DEPLOY_ENV_FILE=str(root / 'deploy/deploy.env'))
        deploy = str(root / 'deploy/deploy.sh')
        command('/bin/bash', deploy, 'init', env=loaded_env)
        state_dir = target / ('.' + project + '-deploy')
        marker = state_dir / ('installed-bundle-' + manifest['release'])
        require(not marker.exists(), 'This bundle is already installed; use status/start, not another overwrite')
        receipt = state_dir / ('restored-bundle-' + manifest['release'])
        require(not receipt.exists(), 'Data already restored by this bundle; use deploy.sh start to retry startup, do not overwrite data again')
        require(not (target / 'releases' / manifest['release']).exists(), 'Release exists; inspect previous installation rather than overwrite again')
        for archive in manifest['imageArchives']:
            print('Loading offline images: ' + archive, flush=True)
            command('docker', 'load', '-i', str(root / archive))
        for image in manifest['images']:
            actual = json.loads(command('docker', 'image', 'inspect', image['tag'], capture=True))[0]
            check_image(image, actual)
        # Existing containers must not be silently stopped/reconfigured by the installer.
        running = command('docker', 'ps', '-q', '--filter', 'label=com.docker.compose.project=' + project, capture=True).strip()
        require(not running, 'Project containers are running; stop the project before invoking overwrite install')
        runtime = target / 'package-runtime' / manifest['release']
        if not runtime.exists():
            runtime.mkdir(parents=True)
            for name in ('runtime', 'config', 'nginx'):
                shutil.copytree(root / 'deploy' / name, runtime / name)
        loaded_env.update(env)
        loaded_env['RUNTIME_ROOT'] = str(runtime)
        compose = ['docker', 'compose', '--project-name', project, '--env-file', '/dev/null',
                   '-f', str(root / 'deploy/docker-compose.yml'), '--profile', 'infra']
        command(*compose, 'create', '--pull', 'never', '--no-build', 'mysql', 'tdengine', 'geoserver', env=loaded_env)
        target_config = json.loads((root / 'migration.target.json').read_text())
        for service in target_config['services']:
            ids = command(*compose, 'ps', '-a', '-q', service, env=loaded_env, capture=True).split()
            require(len(ids) == 1, 'Ambiguous target container: ' + service)
            target_config['services'][service]['name'] = ids[0]
        target_config['external_writers_fenced'] = True
        configured = state_dir / ('bundle-target-' + manifest['release'] + '.json')
        configured.write_text(json.dumps(target_config, indent=2))
        command('python3', str(root / 'deploy/migration.py'), 'restore', '--config', str(configured),
                '--bundle', str(root / 'data'), '--data-root', data_root, '--project', project,
                '--confirm-overwrite', 'OVERWRITE-TARGET', '--accept-original-accounts')
        receipt.write_text(json.dumps({'release': manifest['release'], 'status': 'restored'}, indent=2))
        release = target / 'releases' / manifest['release']
        require(not release.exists(), 'Release already exists; do not overwrite immutable application artifacts')
        release.mkdir(parents=True)
        shutil.copytree(root / 'web', release / 'web')
        for name in ('config', 'nginx', 'runtime'):
            shutil.copytree(root / 'deploy' / name, release / name)
        shutil.copy2(root / 'deploy/docker-compose.yml', release / 'docker-compose.yml')
        final_env = dict(env, RUNTIME_ROOT=str(release), RELEASE_PATH=str(release))
        write_env(release / 'deploy.env', final_env)
        (release / 'ready').touch()
        (state_dir / 'pending-tag').write_text(manifest['release'] + '\n')
        # Starting release uses the original DB accounts and does not rebuild/pull images.
        command('/bin/bash', deploy, 'start', env=dict(loaded_env, DEPLOY_ENV_FILE=str(root / 'deploy/deploy.env')))
        marker.write_text(json.dumps({'release': manifest['release'], 'status': 'installed'}, indent=2))
        print('Installed successfully at ' + data_root)
        print('Application checks passed. Validate login, map, upload and device connections before public exposure.')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('action', choices=['verify', 'install'])
    parser.add_argument('--confirm-overwrite')
    parser.add_argument('--accept-original-accounts', action='store_true')
    parser.add_argument('--external-writers-stopped', action='store_true')
    parser.add_argument('--allow-data-on-rootfs', action='store_true')
    args = parser.parse_args()
    root = Path(__file__).resolve().parent.parent
    os.umask(0o077)
    if args.action == 'verify':
        verify_checksums(root)
        print('All package checksums verified')
    else:
        install(root, args)


if __name__ == '__main__':
    try:
        main()
    except (ValueError, RuntimeError, OSError) as error:
        print('ERROR: ' + str(error), file=sys.stderr)
        sys.exit(1)
