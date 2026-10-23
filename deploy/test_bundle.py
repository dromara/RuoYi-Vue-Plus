import importlib.util
import json
from pathlib import Path
import tempfile
import unittest

spec = importlib.util.spec_from_file_location('bundle', Path(__file__).with_name('bundle.py'))
bundle = importlib.util.module_from_spec(spec)
spec.loader.exec_module(bundle)


class BundleTests(unittest.TestCase):
    def test_immutable_package_manifest_rejects_modified_artifact(self):
        with tempfile.TemporaryDirectory() as name:
            root = Path(name)
            (root / 'web').mkdir()
            (root / 'web/index.html').write_text('original')
            bundle.write_checksums(root)
            bundle.verify_checksums(root)
            (root / 'web/index.html').write_text('changed')
            with self.assertRaises(ValueError):
                bundle.verify_checksums(root)

    def test_private_env_keeps_literal_source_credentials(self):
        with tempfile.TemporaryDirectory() as name:
            target = Path(name) / 'deploy.env'
            bundle.write_env(target, {'DB_PASSWORD': 'a$#&secret', 'JAVA_OPTS': '-Xms2g -Xmx2g'})
            self.assertEqual(bundle.read_env(target)['DB_PASSWORD'], 'a$#&secret')
            self.assertEqual(bundle.read_env(target)['JAVA_OPTS'], '-Xms2g -Xmx2g')
            self.assertEqual(target.stat().st_mode & 0o777, 0o600)

    def test_environment_changes_cannot_redirect_protected_restore_targets(self):
        settings = {'DATA_ROOT': '/data/other-app', 'APP_NAME': 'nanda-gis'}
        with self.assertRaises(ValueError):
            bundle.check_target(settings, '/data/nanda-gis', 'nanda-gis')

    def test_images_must_match_recorded_id_and_amd64(self):
        expected = {'tag': 'mysql:8.4.9', 'id': 'sha256:a'}
        with self.assertRaises(ValueError):
            bundle.check_image(expected, {'Id': 'sha256:a', 'Architecture': 'arm64'})
        with self.assertRaises(ValueError):
            bundle.check_image(expected, {'Id': 'sha256:b', 'Architecture': 'amd64'})
        bundle.check_image(expected, {'Id': 'sha256:a', 'Architecture': 'amd64'})


if __name__ == '__main__':
    unittest.main(verbosity=2)
