"""Add the two verified NeoForge binaries to the Fabric release manifest."""
import json
import shutil
import sys
import tomllib
import zipfile
from pathlib import Path

from package_fabric_build import ArtifactError, sha256_file


def validate_neo(path, version, games):
    with zipfile.ZipFile(path) as jar:
        meta = tomllib.loads(jar.read("META-INF/neoforge.mods.toml").decode())
        if jar.testzip() or "net/kyrptonaught/quickshulker/QuickShulker.class" not in jar.namelist():
            raise ArtifactError(f"Invalid NeoForge archive: {path}")
    mod = meta["mods"][0]
    deps = {dep["modId"]: dep["versionRange"] for dep in meta["dependencies"]["quickshulker"]}
    if (mod["modId"] != "quickshulker" or mod["version"] != f"{version}-{games[0]}"
            or deps.get("minecraft") != "[" + ",".join(games) + "]" or "neoforge" not in deps):
        raise ArtifactError(f"Incorrect NeoForge metadata: {path}")


def append_neo(source, output):
    manifest = output / "release-manifest.json"
    release = json.loads(manifest.read_text(encoding="utf-8"))
    version = release["version"]
    config = json.loads(Path("development.json").read_text(encoding="utf-8"))
    groups = config["neoforgeCompatibilityGroups"]
    covered = {v for g in groups for v in g["minecraftVersions"]}
    ranges = [g["minecraftVersions"] for g in groups]
    ranges.extend([key.removesuffix("-neoforge")] for key in config["targets"]
                  if key.endswith("-neoforge") and key.removesuffix("-neoforge") not in covered)
    for games in ranges:
        name = f"quickshulkermore-{version}-mc{'-'.join(games)}-neoforge.jar"
        path = source / name
        validate_neo(path, version, games)
        digest = sha256_file(path)
        if (source / (name + ".sha256")).read_text().split()[0] != digest:
            raise ArtifactError(f"Bad NeoForge checksum: {name}")
        shutil.copyfile(path, output / name)
        release["artifacts"].append({
            "artifact": name, "loader": "neoforge", "sha256": digest,
            "target": games[0] + "-neoforge", "minecraft_version": games[0],
            "minecraft_versions": games,
        })
    manifest.write_text(json.dumps(release, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    append_neo(Path(sys.argv[1]), Path(sys.argv[2]))
