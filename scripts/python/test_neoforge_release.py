import hashlib
import json
from pathlib import Path
import tempfile
import unittest
import zipfile

from package_fabric_build import ArtifactError
from package_neoforge import validate_neo
from publish_modrinth import release_plan


class NeoReleaseTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        self.jar = self.root / "shared-neoforge.jar"
        with zipfile.ZipFile(self.jar, "w") as archive:
            archive.writestr("META-INF/neoforge.mods.toml", """
[[mods]]
modId = "quickshulker"
version = "1.1.0-26.4"
[[dependencies.quickshulker]]
modId = "minecraft"
versionRange = "[26.4,26.4.1]"
[[dependencies.quickshulker]]
modId = "neoforge"
versionRange = "[26.4.0.25-beta,26.5)"
""")
            archive.writestr("net/kyrptonaught/quickshulker/QuickShulker.class", b"fixture")

    def test_shared_neo_upload_has_no_fabric_dependencies(self):
        games = ["26.4", "26.4.1"]
        entry = {"loader": "neoforge", "minecraft_versions": games,
                 "artifact": self.jar.name, "sha256": hashlib.sha256(self.jar.read_bytes()).hexdigest()}
        (self.root / "release-manifest.json").write_text(json.dumps({
            "version": "1.1.0", "commit": "test", "artifacts": [entry]}), encoding="utf-8")
        [(path, data)] = release_plan(self.root, "project", "Release notes")
        self.assertEqual(path, self.jar)
        self.assertEqual(data["game_versions"], games)
        self.assertEqual(data["loaders"], ["neoforge"])
        self.assertEqual(data["dependencies"], [])

    def test_incorrect_version_or_range_is_rejected(self):
        with self.assertRaises(ArtifactError):
            validate_neo(self.jar, "1.1.0", ["26.4"])
        with self.assertRaises(ArtifactError):
            validate_neo(self.jar, "1.1.1", ["26.4", "26.4.1"])
