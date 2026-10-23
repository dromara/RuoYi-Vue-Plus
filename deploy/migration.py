#!/usr/bin/env python3
"""Cold, local-host export/restore of MySQL, TDengine and GeoServer trees.

No remote login or credential discovery. Destructive commands require explicit tokens.
"""
import argparse
from contextlib import contextmanager
from datetime import datetime, timezone
import fcntl
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import platform
import re
import shutil
import subprocess
import sys
import tarfile
import urllib.parse
import uuid
import xml.etree.ElementTree as ET

SERVICES = ('mysql', 'tdengine', 'geoserver')
ROOT = Path(__file__).resolve().parent


def require(condition, message):
    if not condition:
        raise ValueError(message)


def run(*command, capture=True):
    result = subprocess.run(command, text=True, stdout=subprocess.PIPE if capture else None,
                            stderr=subprocess.PIPE if capture else None)
    if result.returncode:
        # Command arguments may contain runtime configuration; never echo them on errors.
        raise RuntimeError(f'{command[0]} failed ({result.returncode}): {(result.stderr or "")[-1200:]}')
    return result.stdout or ''


def atomic_json(path, value):
    path = Path(path)
    temp = path.with_name(path.name + '.tmp')
    with temp.open('w') as stream:
        json.dump(value, stream, indent=2, ensure_ascii=False)
        stream.write('\n')
        stream.flush()
        os.fsync(stream.fileno())
    temp.replace(path)
    directory = os.open(str(path.parent), os.O_RDONLY)
    try:
        os.fsync(directory)
    finally:
        os.close(directory)


def canonical(path):
    path = Path(path)
    require(path.is_absolute() and str(path) == str(path.resolve()),
            f'Path must be absolute, canonical and without symlinks: {path}')
    return path


def contained(path, root):
    return path == root or root in path.parents


def validate_target_paths(root, paths):
    root = canonical(root)
    paths = [canonical(path) for path in paths]
    for index, path in enumerate(paths):
        require(path != root and contained(path, root), f'Target outside dedicated DATA_ROOT: {path}')
        require(not contained(path, root / '.migration'), 'Data target overlaps migration work area')
        for other in paths[:index]:
            require(not contained(path, other) and not contained(other, path), 'Data paths overlap')
    return paths


def digest(path):
    result = hashlib.sha256()
    with Path(path).open('rb') as stream:
        for chunk in iter(lambda: stream.read(4 * 1024 * 1024), b''):
            result.update(chunk)
    return result.hexdigest()


def verify_checksum(path, expected):
    require(re.fullmatch(r'[0-9a-f]{64}', expected or '') is not None, 'Invalid SHA256')
    require(digest(path) == expected, f'Checksum mismatch: {Path(path).name}')


def member_path(name):
    require(not name.startswith('/'), 'Absolute path in archive')
    path = PurePosixPath(name)
    require('..' not in path.parts, 'Parent traversal in archive')
    return path


def scan_archive(archive):
    size = 0
    names, links, members = set(), set(), []
    with tarfile.open(archive, 'r:*') as stream:
        for member in stream:
            path = member_path(member.name)
            require(path not in names, 'Duplicate archive path')
            names.add(path)
            require(member.isfile() or member.isdir() or member.issym() or member.islnk(),
                    'Devices/FIFO/socket entries are not supported')
            if member.issym():
                # Official MySQL creates this inert runtime socket link in its datadir.
                mysql_socket = str(path) == 'mysql.sock' and member.linkname == '/var/run/mysqld/mysqld.sock'
                require(not member.linkname.startswith('/') or mysql_socket, 'External symlink in archive')
                require('..' not in PurePosixPath(member.linkname).parts,
                        'Parent-relative symlink cannot be safely relocated without catalog review')
                links.add(path)
            elif member.islnk():
                member_path(member.linkname)
                links.add(path)
            members.append((path, member))
            if member.isfile():
                size += member.size
    for path, member in members:
        require(not any(parent in links for parent in path.parents), 'Archive writes through symlink')
        require(not (member.mode & 0o7000), 'Setuid/setgid/sticky permission entries require manual review')
        if member.islnk():
            target = member_path(member.linkname)
            require(target in names and target not in links, 'Invalid hard link')
    require(bool(members), 'Empty archive')
    return size


def check_compatibility(service, source, target):
    require(source.get('version') == target.get('version'), f'{service}: exact version differs')
    require(source.get('architecture') == target.get('architecture'), f'{service}: architecture differs')
    if service in ('mysql', 'tdengine') and source.get('image_id') and target.get('image_id'):
        require(source['image_id'] == target['image_id'], f'{service}: physical migration requires identical Docker image IDs')
    if service == 'tdengine':
        require(source.get('endpoint') == target.get('endpoint'),
                'TDengine: persisted dnode endpoint differs; cold import cannot rewrite it')


def verify_quiescent(config):
    assert_stopped(config)
    if not shutil.which('docker'):
        require(all(unit['kind'] != 'docker' for unit in units(config)), 'Docker CLI missing for configured container units')
        return
    ids = run('docker', 'ps', '-q').split()
    paths = [Path(entry['host']) for data in config['services'].values() for entry in data['paths']]
    if ids:
        for container in json.loads(run('docker', 'inspect', *ids)):
            name = container['Name'].lstrip('/')
            for mount in container.get('Mounts', []):
                path = Path(mount['Source']).resolve()
                if any(contained(path, target) or contained(target, path) for target in paths):
                    raise ValueError(f'Running container {name} still mounts data selected for migration')


def validate_config(config):
    require(config.get('schema') == 1, 'Expected migration configuration schema=1')
    require(config.get('external_writers_fenced') is True,
            'Explicit external_writers_fenced=true acknowledgement required')
    require(bool(config.get('services')) and set(config['services']) <= set(SERVICES),
            'Configure mysql/tdengine/geoserver hosted on this machine')
    require(isinstance(config.get('writers'), list), 'List all application/writer units before services')
    if 'geoserver' in config['services']:
        require(config.get('geoserver_catalog_reviewed') is True,
                'Review GeoServer external files, stores, styles and security; set geoserver_catalog_reviewed=true')
    labels, paths = set(), []
    units = list(config['writers']) + list(config['services'].values())
    for unit in units:
        require(unit.get('kind') in ('docker', 'systemd'), 'Unit kind must be docker or systemd')
        require(re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9_.@-]*', unit.get('name', '')) is not None, 'Invalid unit name')
        require('CHANGE_ME' not in unit['name'], 'Replace placeholder unit names')
    for service, data in config['services'].items():
        require('CHANGE_ME' not in data.get('version', ''), f'{service}: replace placeholder version')
        require(data.get('storage_reviewed') is True,
                f'{service}: confirm storage_reviewed=true after checking external tablespaces/keys/catalog paths')
        require(re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9._+-]*', data.get('version', '')) is not None,
                f'{service}: explicitly declare verified exact version')
        require(bool(data.get('paths')), f'{service}: no data directories configured')
        for entry in data['paths']:
            label = entry.get('id', '')
            require(re.fullmatch(r'[a-z][a-z0-9_-]*', label) is not None and label not in labels, 'Duplicate/invalid path ID')
            labels.add(label)
            path = canonical(entry['host'])
            require(not (path / '.deployment-owner').exists(), 'Refusing an entire deployment root; select service-specific data paths')
            require(not any(part.startswith('.migration') for part in path.parts), 'Refusing migration workspace as service data')
            require(len(path.parts) >= 3, 'Refusing broad root directory')
            runtime = PurePosixPath(entry['runtime'])
            require(runtime.is_absolute() and '..' not in runtime.parts, 'runtime path must be absolute')
            paths.append(path)
        if service == 'tdengine':
            require(data.get('single_node') is True, 'Only single-node TDengine cold migration is supported')
            require('CHANGE_ME' not in data.get('endpoint', ''), 'Replace placeholder TDengine endpoint')
            require(re.fullmatch(r'[A-Za-z0-9_.-]+:[0-9]+', data.get('endpoint', '')) is not None,
                    'Set verified SHOW DNODES endpoint, including native port')
        if service == 'mysql':
            require(data.get('standalone') is True, 'Only standalone MySQL cold migration is supported')
            require(data.get('lower_case_table_names') in (0, 1, 2), 'Declare MySQL lower_case_table_names')
    for index, path in enumerate(paths):
        for other in paths[:index]:
            require(not contained(path, other) and not contained(other, path), 'Service data paths overlap')


def inspect_unit(unit):
    if unit['kind'] == 'docker':
        return json.loads(run('docker', 'inspect', unit['name']))[0]
    return None


def running(unit):
    if unit['kind'] == 'docker':
        return bool(inspect_unit(unit)['State']['Running'])
    return subprocess.run(['systemctl', 'is-active', '--quiet', unit['name']]).returncode == 0


def stop_unit(unit):
    if not running(unit):
        return
    if unit['kind'] == 'docker':
        run('docker', 'stop', '--time', '180', unit['name'])
        state = inspect_unit(unit)['State']
        require(not state['Running'] and state.get('ExitCode') == 0 and not state.get('OOMKilled'),
                f'{unit["name"]}: unclean/forced shutdown; do not archive')
    else:
        run('systemctl', 'stop', unit['name'])
        require(run('systemctl', 'show', '--property=Result', '--value', unit['name']).strip() == 'success',
                f'{unit["name"]}: systemd shutdown failed')
    require(not running(unit), f'{unit["name"]}: still running')


def units(config):
    return config['writers'] + [config['services'][key] for key in ('geoserver', 'mysql', 'tdengine') if key in config['services']]


def check_clean_stopped(unit):
    if unit['kind'] == 'docker':
        state = inspect_unit(unit)['State']
        require(state.get('Status') in ('created', 'exited') and state.get('ExitCode') == 0 and not state.get('OOMKilled'),
                f'{unit["name"]}: unsafe stopped container state')
    elif unit['kind'] == 'systemd':
        require(run('systemctl', 'show', '--property=Result', '--value', unit['name']).strip() == 'success',
                f'{unit["name"]}: previous systemd failure; verify clean shutdown')


def assert_stopped(config):
    for unit in units(config):
        require(not running(unit), f'{unit["name"]} must remain stopped')
        check_clean_stopped(unit)


def metadata(service, data):
    result = {'version': data['version'], 'architecture': platform.machine().replace('x86_64', 'amd64').replace('aarch64', 'arm64'),
              'image_id': None, 'kind': data['kind']}
    if data['kind'] == 'docker':
        container = inspect_unit(data)
        image = json.loads(run('docker', 'image', 'inspect', container['Image']))[0]
        result.update(architecture=image['Architecture'], image_id=container['Image'], image_ref=container['Config']['Image'])
        mounts = container.get('Mounts', [])
        for entry in data['paths']:
            matches = [m for m in mounts if m['Destination'].rstrip('/') == entry['runtime'].rstrip('/')]
            require(len(matches) == 1 and Path(matches[0]['Source']).resolve() == Path(entry['host']),
                    f'{service}/{entry["id"]}: host path does not match inspected Docker mount')
            for mount in mounts:
                if mount['Destination'].startswith(entry['runtime'].rstrip('/') + '/'):
                    raise ValueError(f'{service}: nested mount must be flattened or separately exported before migration')
        if service == 'tdengine':
            env = dict(v.split('=', 1) for v in container['Config'].get('Env', []) if '=' in v)
            hostname = env.get('TAOS_FQDN') or container['Config'].get('Hostname')
            require(data['endpoint'].split(':')[0] == hostname,
                    'TDengine endpoint differs from TAOS_FQDN/hostname; configure verified single-node identity first')
    if service == 'mysql':
        result['lower_case_table_names'] = data['lower_case_table_names']
    if service == 'tdengine':
        result['endpoint'] = data['endpoint']
    return result


def inspect_catalog(data):
    roots = [(Path(p['host']), PurePosixPath(p['runtime'])) for p in data['paths']]
    for host, runtime in roots:
        for filename in ('datastore.xml', 'coveragestore.xml'):
            for xml in host.rglob(filename):
                tree = ET.parse(xml)
                for element in tree.iter():
                    value = (element.text or '').strip()
                    key = element.attrib.get('key', '').lower()
                    if key == 'dbtype':
                        raise ValueError('GeoServer external database store detected; migrate that database separately')
                    if key not in ('url', 'directory', 'database') and element.tag.rsplit('}', 1)[-1] != 'url':
                        continue
                    if not value:
                        continue
                    require(not value.startswith(('http:', 'https:', 'jdbc:')), 'GeoServer external store requires separate migration')
                    if value.startswith('file:'):
                        parsed = urllib.parse.urlsplit(value)
                        require(not parsed.netloc, 'GeoServer remote file authority not supported')
                        value = urllib.parse.unquote(parsed.path)
                    if value.startswith('/'):
                        target = PurePosixPath(value)
                        require(any(target == r or r in target.parents for _, r in roots),
                                'GeoServer absolute file path not included; add an extra data path with the same runtime path')
                    else:
                        require('..' not in PurePosixPath(value).parts, 'GeoServer relative traversal requires catalog review')


def verify_storage(service, data):
    paths = [Path(entry['host']) for entry in data['paths']]
    if service == 'mysql':
        require(any((path / 'auto.cnf').is_file() and (path / 'mysql').exists() for path in paths),
                'MySQL full data directory (including system database/accounts and auto.cnf) is missing')
    elif service == 'tdengine':
        require(any((path / 'dnode/dnode.json').is_file() for path in paths), 'TDengine full dnode data directory missing')
    else:
        require(any((path / 'global.xml').is_file() and (path / 'security').is_dir() and (path / 'workspaces').is_dir()
                    for path in paths), 'GeoServer complete catalog/security/workspaces missing')


def load_config(path):
    config = json.loads(Path(path).read_text())
    validate_config(config)
    return config


@contextmanager
def lock(path):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open('a') as stream:
        fcntl.flock(stream, fcntl.LOCK_EX | fcntl.LOCK_NB)
        yield


def archive_tree(source, destination):
    run('tar', '--create', '--file', str(destination), '--numeric-owner', '--acls', '--xattrs', '--sparse',
        '--directory', str(source), '.')
    return scan_archive(destination)


def extract_tree(archive, destination):
    destination.mkdir(parents=True)
    run('tar', '--extract', '--file', str(archive), '--numeric-owner', '--same-owner', '--same-permissions',
        '--acls', '--xattrs', '--delay-directory-restore', '--directory', str(destination))
    if sys.platform == 'linux':
        run('tar', '--compare', '--file', str(archive), '--numeric-owner', '--directory', str(destination))


def verify_bundle(bundle, complete=True):
    bundle = canonical(bundle)
    manifest_path = bundle / 'manifest.json'
    require(not manifest_path.is_symlink(), 'Manifest symlink is not allowed')
    manifest = json.loads(manifest_path.read_text())
    require(manifest.get('format') == 'nanda-gis-cold-v1', 'Unsupported migration bundle format')
    selected = set(manifest.get('services', {}))
    require(bool(selected) and selected <= set(SERVICES), 'Invalid service bundle')
    if complete:
        require(selected == set(SERVICES), 'Incomplete service bundle; merge source-host bundles first')
    seen = set()
    for service in selected:
        require(bool(manifest['services'][service].get('archives')), 'Empty service bundle')
        for entry in manifest['services'][service]['archives']:
            name = entry['file']
            require(re.fullmatch(r'[a-z][a-z0-9_-]*\.tar', name) is not None and name not in seen, 'Invalid archive filename')
            seen.add(name)
            archive = bundle / name
            require(archive.is_file() and not archive.is_symlink(), 'Missing archive or symlink')
            verify_checksum(archive, entry['sha256'])
            size = scan_archive(archive)
            require(size == entry['bytes'], 'Archive size mismatch')
    return manifest


def replace_trees(entries, journal):
    for entry in entries:
        require(Path(entry['staged']).is_dir(), 'Missing staged tree')
        require(not Path(entry['previous']).exists(), 'Previous backup already exists')
    record = {'format': 'nanda-gis-swap-v1', 'status': 'replacing', 'entries': entries}
    atomic_json(journal, record)
    try:
        for entry in entries:
            live, staged, previous = (Path(entry[key]) for key in ('live', 'staged', 'previous'))
            previous.parent.mkdir(parents=True, exist_ok=True)
            entry['had_live'] = live.exists()
            entry['phase'] = 'moving_old'
            atomic_json(journal, record)
            if entry['had_live']:
                live.rename(previous)
            entry['phase'] = 'installing'
            atomic_json(journal, record)
            staged.rename(live)
            for parent in {live.parent, staged.parent, previous.parent}:
                descriptor = os.open(str(parent), os.O_RDONLY)
                try:
                    os.fsync(descriptor)
                finally:
                    os.close(descriptor)
            entry['phase'] = 'installed'
            atomic_json(journal, record)
        record['status'] = 'restored'
        atomic_json(journal, record)
    except BaseException:
        rollback_trees(journal)
        raise


def rollback_trees(journal):
    record = json.loads(Path(journal).read_text())
    require(record.get('format') == 'nanda-gis-swap-v1', 'Invalid journal')
    require(record.get('status') != 'rolled_back', 'Migration already rolled back')
    for entry in reversed(record['entries']):
        if 'phase' not in entry:
            continue
        live, staged, previous = (Path(entry[key]) for key in ('live', 'staged', 'previous'))
        if not staged.exists() and live.exists():
            live.rename(staged)
        if previous.exists():
            require(not live.exists(), 'Rollback target occupied')
            previous.rename(live)
        elif entry.get('had_live'):
            require(live.exists(), 'Original tree missing; manual recovery required')
        for parent in {live.parent, staged.parent, previous.parent}:
            if parent.exists():
                descriptor = os.open(str(parent), os.O_RDONLY)
                try:
                    os.fsync(descriptor)
                finally:
                    os.close(descriptor)
        entry['phase'] = 'rolled_back'
        atomic_json(journal, record)
    record['status'] = 'rolled_back'
    atomic_json(journal, record)


def export_bundle(args):
    config = load_config(args.config)
    require(args.confirm_stop == 'STOP-SOURCE', 'Pass --confirm-stop STOP-SOURCE to authorize downtime')
    output = canonical(args.output)
    require(not output.exists(), 'Export path already exists; never overwrite an archive')
    service_meta = {key: metadata(key, value) for key, value in config['services'].items()}
    paths = [Path(p['host']) for s in config['services'].values() for p in s['paths']]
    for path in paths:
        require(path.is_dir() and any(path.iterdir()), f'Source data directory empty/missing: {path}')
        require(not contained(output, path), 'Archive destination is inside source data')
    for service, data in config['services'].items():
        verify_storage(service, data)
    if 'geoserver' in config['services']:
        inspect_catalog(config['services']['geoserver'])
    output.parent.mkdir(parents=True, exist_ok=True)
    required_bytes = sum(sum(p.stat().st_size for p in path.rglob('*') if p.is_file() and not p.is_symlink()) for path in paths)
    require(shutil.disk_usage(output.parent).free > required_bytes * 1.1 + 1024**3, 'Insufficient archive space (data + 10% + 1GiB)')
    with lock('/run/lock/nanda-gis-migration.lock'):
        for unit in units(config):
            stop_unit(unit)
        verify_quiescent(config)
        output.mkdir(mode=0o700)
        manifest = {'format': 'nanda-gis-cold-v1', 'created': datetime.now(timezone.utc).isoformat(),
                    'services': {}, 'warning': 'Full databases include original accounts/passwords. Trusted archive only.'}
        for service in config['services']:
            data = config['services'][service]
            record = dict(service_meta[service], archives=[])
            for path in data['paths']:
                verify_quiescent(config)
                archive = output / (path['id'] + '.tar')
                size = archive_tree(Path(path['host']), archive)
                record['archives'].append({'id': path['id'], 'runtime': path['runtime'], 'file': archive.name,
                                           'sha256': digest(archive), 'bytes': size})
            manifest['services'][service] = record
        verify_quiescent(config)
        atomic_json(output / 'manifest.json', manifest)
        verify_bundle(output, complete=False)
        print(f'Export verified: {output}\nSource services remain STOPPED; resume manually in dependency order.')


def merge_bundles(args):
    output = canonical(args.output)
    require(not output.exists(), 'Merge output already exists')
    manifests = [(canonical(path), verify_bundle(path, complete=False)) for path in args.bundle]
    services, filenames = set(), set()
    required_bytes = 0
    for path, manifest in manifests:
        for service, record in manifest['services'].items():
            require(service not in services, 'Duplicate service across bundles')
            services.add(service)
            for entry in record['archives']:
                require(entry['file'] not in filenames, 'Duplicate archive ID across hosts')
                filenames.add(entry['file'])
                required_bytes += (path / entry['file']).stat().st_size
    require(services == set(SERVICES), 'Merge requires all three services')
    output.parent.mkdir(parents=True, exist_ok=True)
    require(shutil.disk_usage(output.parent).free > required_bytes + 1024**3, 'Insufficient space for merged bundle')
    output.mkdir(mode=0o700)
    combined = {'format': 'nanda-gis-cold-v1', 'created': datetime.now(timezone.utc).isoformat(), 'services': {}}
    for path, manifest in manifests:
        for service, record in manifest['services'].items():
            for entry in record['archives']:
                shutil.copy2(path / entry['file'], output / entry['file'])
            combined['services'][service] = record
    atomic_json(output / 'manifest.json', combined)
    verify_bundle(output)
    print(f'Complete verified bundle: {output}')


def restore_bundle(args):
    config = load_config(args.config)
    require(set(config['services']) == set(SERVICES), 'Target must configure all three services')
    require(args.confirm_overwrite == 'OVERWRITE-TARGET', 'Pass --confirm-overwrite OVERWRITE-TARGET to authorize replacement')
    require(args.accept_original_accounts, 'Pass --accept-original-accounts: source accounts/passwords are preserved')
    root = canonical(args.data_root)
    require(len(root.parts) >= 3, 'Use a dedicated DATA_ROOT')
    marker = root / '.deployment-owner'
    require(marker.is_file() and marker.read_text().strip() == args.project, 'Run deploy.sh init for this dedicated DATA_ROOT first')
    manifest = verify_bundle(args.bundle)
    entries, space = [], 0
    for service in SERVICES:
        data = config['services'][service]
        source = manifest['services'][service]
        target = metadata(service, data)
        check_compatibility(service, source, target)
        if service == 'mysql':
            require(source['lower_case_table_names'] == target['lower_case_table_names'], 'MySQL lower_case_table_names differs')
        source_paths = {p['id']: p for p in source['archives']}
        require(set(source_paths) == {p['id'] for p in data['paths']}, 'Target data path IDs do not match bundle')
        for path in data['paths']:
            archived = source_paths[path['id']]
            require(path['runtime'] == archived['runtime'], 'Runtime mount path differs; preserve path for cold migration')
            entries.append({'id': path['id'], 'live': path['host'], 'archive': archived['file']})
            space += archived['bytes']
    validate_target_paths(root, [Path(entry['live']) for entry in entries])
    require(shutil.disk_usage(root).free > space * 1.1 + 1024**3, 'Need space for staged data + 10% + 1GiB; old data is retained')
    with lock(root / ('.' + args.project + '-deploy') / 'deploy.lock'), lock('/run/lock/nanda-gis-migration.lock'):
        run_id = datetime.now(timezone.utc).strftime('%Y%m%dT%H%M%SZ') + '-' + uuid.uuid4().hex[:6]
        work = root / '.migration' / run_id
        require(not (root / '.migration').is_symlink(), 'Migration workspace symlink forbidden')
        work.mkdir(parents=True, mode=0o700)
        for entry in entries:
            entry['staged'] = str(work / 'staged' / entry['id'])
            entry['previous'] = str(work / 'previous' / entry['id'])
            extract_tree(Path(args.bundle) / entry['archive'], Path(entry['staged']))
            require(Path(entry['live']).parent.stat().st_dev == Path(entry['staged']).stat().st_dev,
                    'Target must be on the same filesystem as DATA_ROOT for atomic directory replacement')
        # Stage and verify everything before taking the destination offline.
        for unit in units(config):
            stop_unit(unit)
        verify_quiescent(config)
        atomic_json(work / 'target-config.json', config)
        replace_trees(entries, work / 'journal.json')
        atomic_json(work / 'manifest.json', manifest)
        print(f'Restored all three services. Previous trees: {work / "previous"}')
        print(f'Journal: {work / "journal.json"}\nTarget remains STOPPED. Configure original credentials/TDengine endpoint before startup.')


def rollback(args):
    require(args.confirm_overwrite == 'OVERWRITE-TARGET', 'Pass --confirm-overwrite OVERWRITE-TARGET')
    root = canonical(args.data_root)
    journal = canonical(args.journal)
    marker = root / '.deployment-owner'
    require(marker.is_file() and marker.read_text().strip() == args.project, 'Rollback project does not own DATA_ROOT')
    require(contained(journal, root / '.migration'), 'Journal must be inside DATA_ROOT/.migration')
    config = load_config(journal.parent / 'target-config.json')
    record = json.loads(journal.read_text())
    validate_target_paths(root, [Path(entry['live']) for entry in record['entries']])
    for entry in record['entries']:
        for key in ('staged', 'previous'):
            require(contained(canonical(entry[key]), journal.parent), 'Invalid journal workspace path')
    with lock(root / ('.' + args.project + '-deploy') / 'deploy.lock'), lock('/run/lock/nanda-gis-migration.lock'):
        for unit in units(config):
            stop_unit(unit)
        verify_quiescent(config)
        rollback_trees(journal)
    print('Previous trees restored; imported trees retained in staged/. Services remain STOPPED.')


def parser():
    result = argparse.ArgumentParser(description=__doc__)
    sub = result.add_subparsers(dest='action', required=True)
    export = sub.add_parser('export', help='stop source writers and services, export complete cold trees')
    export.add_argument('--config', required=True)
    export.add_argument('--output', required=True)
    export.add_argument('--confirm-stop', required=True)
    restore = sub.add_parser('restore', help='verify, stage, stop target, replace while retaining original trees')
    restore.add_argument('--config', required=True)
    restore.add_argument('--bundle', required=True)
    restore.add_argument('--data-root', default='/data/nanda-gis')
    restore.add_argument('--project', default='nanda-gis')
    restore.add_argument('--confirm-overwrite', required=True)
    restore.add_argument('--accept-original-accounts', action='store_true')
    back = sub.add_parser('rollback', help='restore old directories using the on-disk journal')
    back.add_argument('--journal', required=True)
    back.add_argument('--data-root', default='/data/nanda-gis')
    back.add_argument('--project', default='nanda-gis')
    back.add_argument('--confirm-overwrite', required=True)
    verify = sub.add_parser('verify', help='read-only checksum/archive verification')
    verify.add_argument('--bundle', required=True)
    merge = sub.add_parser('merge', help='merge verified per-host bundles after a coordinated write freeze')
    merge.add_argument('--bundle', action='append', required=True)
    merge.add_argument('--output', required=True)
    return result


def main():
    args = parser().parse_args()
    os.umask(0o077)
    if args.action == 'verify':
        manifest = verify_bundle(args.bundle, complete=False)
        print(json.dumps(manifest, indent=2, ensure_ascii=False))
        return
    if args.action == 'merge':
        merge_bundles(args)
        return
    require(sys.platform == 'linux' and os.geteuid() == 0, 'Run via migrate.sh on the relevant Linux server with su/root')
    require(re.fullmatch(r'[a-z0-9][a-z0-9_-]*', getattr(args, 'project', 'nanda-gis')), 'Invalid project name')
    {'export': export_bundle, 'restore': restore_bundle, 'rollback': rollback}[args.action](args)


if __name__ == '__main__':
    try:
        main()
    except (ValueError, RuntimeError, OSError, tarfile.TarError) as error:
        print('ERROR: ' + str(error), file=sys.stderr)
        sys.exit(1)
