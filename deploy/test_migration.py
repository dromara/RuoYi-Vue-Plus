#!/usr/bin/env python3
import hashlib
import importlib.util
import io
import json
import os
from pathlib import Path
import tarfile
import tempfile
import unittest
from unittest.mock import patch

SPEC = importlib.util.spec_from_file_location('migration', Path(__file__).with_name('migration.py'))
migration = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(migration)


class MigrationTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory(prefix='gis-migration-test-')
        self.root = Path(self.temp.name).resolve()

    def tearDown(self):
        self.temp.cleanup()

    def archive(self, name='data.tar', entries=None):
        archive = self.root / name
        with tarfile.open(archive, 'w') as output:
            for filename, content, kind in entries or [('database.ibd', b'original bytes', 'file')]:
                entry = tarfile.TarInfo(filename)
                if kind == 'symlink':
                    entry.type = tarfile.SYMTYPE
                    entry.linkname = content.decode()
                    output.addfile(entry)
                else:
                    entry.size = len(content)
                    output.addfile(entry, io.BytesIO(content))
        return archive

    @unittest.skipUnless(os.geteuid() == 0 and os.uname().sysname == 'Linux', 'GNU tar ownership test needs isolated Linux root')
    def test_real_tar_preserves_bytes_modes_owner_and_roundtrip(self):
        source = self.root / 'source'
        source.mkdir()
        data = source / '中文.bin'
        data.write_bytes(b'\\x00data\\xff' * 1024)
        data.chmod(0o640)
        os.chown(data, 1234, 2345)
        (source / 'link').symlink_to('中文.bin')
        archive = self.root / 'roundtrip.tar'
        migration.archive_tree(source, archive)
        target = self.root / 'extracted'
        migration.extract_tree(archive, target)
        self.assertEqual((target / '中文.bin').read_bytes(), data.read_bytes())
        self.assertEqual((target / '中文.bin').stat().st_uid, 1234)
        self.assertEqual((target / '中文.bin').stat().st_gid, 2345)
        self.assertEqual((target / '中文.bin').stat().st_mode & 0o777, 0o640)
        self.assertEqual(os.readlink(target / 'link'), '中文.bin')

    def test_archive_rejects_parent_escape(self):
        archive = self.archive(entries=[('../outside', b'bad', 'file')])
        with self.assertRaises(ValueError):
            migration.scan_archive(archive)

    def test_archive_rejects_absolute_member(self):
        archive = self.archive(entries=[('/etc/passwd', b'bad', 'file')])
        with self.assertRaises(ValueError):
            migration.scan_archive(archive)

    def test_archive_rejects_external_symlink(self):
        archive = self.archive(entries=[('outside', b'/data/another-app', 'symlink')])
        with self.assertRaises(ValueError):
            migration.scan_archive(archive)

    def test_archive_keeps_official_mysql_runtime_socket_symlink(self):
        archive = self.archive(entries=[('mysql.sock', b'/var/run/mysqld/mysqld.sock', 'symlink'),
                                        ('database.ibd', b'data', 'file')])
        self.assertEqual(migration.scan_archive(archive), 4)

    def test_archive_rejects_writing_through_symlink(self):
        archive = self.archive(entries=[('link', b'dir', 'symlink'), ('link/file', b'bad', 'file')])
        with self.assertRaises(ValueError):
            migration.scan_archive(archive)

    def test_archive_accepts_relative_links_and_measures_real_payload(self):
        archive = self.archive(entries=[('data/file', b'12345', 'file'), ('link', b'data/file', 'symlink')])
        self.assertEqual(migration.scan_archive(archive), 5)

    def test_target_paths_cannot_escape_project_or_overlap(self):
        for paths in ([self.root / '..' / 'escape'], [self.root / 'mysql', self.root / 'mysql/sub']):
            with self.subTest(paths=paths), self.assertRaises(ValueError):
                migration.validate_target_paths(self.root, paths)

    def test_compatibility_rejects_different_mysql_image(self):
        source = {'version': '8.4.9', 'architecture': 'amd64', 'image_id': 'sha256:source'}
        target = dict(source, image_id='sha256:other')
        with self.assertRaises(ValueError):
            migration.check_compatibility('mysql', source, target)

    def test_compatibility_rejects_changed_tdengine_endpoint(self):
        source = {'version': '3.3.6.13', 'architecture': 'amd64', 'image_id': 'sha256:taos', 'endpoint': 'test-node:6030'}
        target = dict(source, endpoint='tdengine:6030')
        with self.assertRaises(ValueError):
            migration.check_compatibility('tdengine', source, target)

    def make_swap(self):
        live = self.root / 'mysql/data'
        staged = self.root / '.migration/run/staged/mysql-data'
        previous = self.root / '.migration/run/previous/mysql-data'
        live.mkdir(parents=True)
        staged.mkdir(parents=True)
        previous.parent.mkdir(parents=True)
        (live / 'old.db').write_bytes(b'old database')
        (staged / 'new.db').write_bytes(b'new database')
        journal = self.root / '.migration/run/journal.json'
        entries = [{'live': str(live), 'staged': str(staged), 'previous': str(previous)}]
        return live, staged, previous, journal, entries

    def test_overwrite_preserves_previous_data_and_explicit_rollback_restores(self):
        live, staged, previous, journal, entries = self.make_swap()
        migration.replace_trees(entries, journal)
        self.assertEqual((live / 'new.db').read_bytes(), b'new database')
        self.assertEqual((previous / 'old.db').read_bytes(), b'old database')
        migration.rollback_trees(journal)
        self.assertEqual((live / 'old.db').read_bytes(), b'old database')
        self.assertEqual((staged / 'new.db').read_bytes(), b'new database')

    def test_failed_second_swap_rolls_back_first_without_deleting_either(self):
        live, staged, previous, journal, entries = self.make_swap()
        other = self.root / 'tdengine/data'
        other.mkdir(parents=True)
        (other / 'original').write_text('TD')
        entries.append({'live': str(other), 'staged': str(self.root / 'missing-stage'),
                        'previous': str(previous.parent / 'taos-data')})
        with self.assertRaises((ValueError, OSError)):
            migration.replace_trees(entries, journal)
        self.assertEqual((live / 'old.db').read_bytes(), b'old database')
        self.assertEqual((staged / 'new.db').read_bytes(), b'new database')
        self.assertEqual((other / 'original').read_text(), 'TD')

    def test_partial_failure_after_first_install_recovers_all_previous_trees(self):
        live, staged, previous, journal, entries = self.make_swap()
        real_rename = Path.rename
        injected = {'done': False}
        def fail_once(path, target):
            if path == staged and not injected['done']:
                injected['done'] = True
                raise OSError('simulated disk failure')
            return real_rename(path, target)
        with patch.object(Path, 'rename', fail_once):
            with self.assertRaises(OSError):
                migration.replace_trees(entries, journal)
        self.assertEqual((live / 'old.db').read_bytes(), b'old database')
        self.assertEqual((staged / 'new.db').read_bytes(), b'new database')
        self.assertEqual(json.loads(journal.read_text())['status'], 'rolled_back')

    def test_merges_distributed_host_bundles_without_losing_a_service(self):
        from types import SimpleNamespace
        sources = []
        for service in ('mysql', 'tdengine', 'geoserver'):
            directory = self.root / service
            directory.mkdir()
            archive = self.archive(service + '.tar')
            archive.rename(directory / archive.name)
            archive = directory / archive.name
            migration.atomic_json(directory / 'manifest.json', {
                'format': 'nanda-gis-cold-v1', 'services': {service: {
                    'version': '1.0', 'architecture': 'amd64', 'archives': [{
                        'id': service, 'runtime': '/original', 'file': archive.name,
                        'sha256': migration.digest(archive), 'bytes': 14,
                    }]}}})
            sources.append(str(directory))
        output = self.root / 'combined'
        migration.merge_bundles(SimpleNamespace(bundle=sources, output=str(output)))
        result = migration.verify_bundle(output)
        self.assertEqual(set(result['services']), {'mysql', 'tdengine', 'geoserver'})
        self.assertEqual(migration.scan_archive(output / 'mysql.tar'), 14)

    def test_abnormal_container_exit_is_not_accepted_as_clean(self):
        unit = {'kind': 'docker', 'name': 'tdengine'}
        for exit_code in (1, 137, 139):
            with self.subTest(exit_code=exit_code), patch.object(migration, 'inspect_unit', return_value={
                'State': {'Status': 'exited', 'ExitCode': exit_code, 'OOMKilled': False}
            }), self.assertRaises(ValueError):
                migration.check_clean_stopped(unit)

    def test_corrupt_archive_fails_before_import(self):
        archive = self.archive()
        expected = hashlib.sha256(archive.read_bytes()).hexdigest()
        archive.write_bytes(archive.read_bytes() + b'corruption')
        with self.assertRaises(ValueError):
            migration.verify_checksum(archive, expected)

    def test_source_configs_require_explicit_writer_acknowledgement(self):
        config = {'services': {}, 'writers': []}
        with self.assertRaises(ValueError):
            migration.validate_config(config)


if __name__ == '__main__':
    unittest.main(verbosity=2)
