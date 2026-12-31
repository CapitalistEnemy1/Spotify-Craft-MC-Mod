"""Prepare isolated compile inputs for one SpotifyCraft project. Python 3.11+."""
import hashlib
import json
import os
import subprocess
import sys
import tempfile
import time
import urllib.request
import zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CHECKS = json.loads((ROOT / "ci/checksums.json").read_text())
FABRIC = "https://maven.fabricmc.net"
CENTRAL = "https://repo.maven.apache.org/maven2"
VERSIONS = {
    "1.21.11": "0.141.7+1.21.11",
    "26.1": "0.155.5+26.1.2",
    "26.1.1": "0.155.5+26.1.2",
    "26.1.2": "0.155.5+26.1.2",
    "26.2": "0.157.0+26.2",
    "26.3": "0.162.0+26.3",
    "26.4.1": "0.169.5+26.4.1",
    "26.4": "0.169.5+26.4.1",
}


def fetch(url, digest=None):
    if not url.startswith("https://"):
        raise ValueError(url)
    for attempt in range(3):
        try:
            with urllib.request.urlopen(url, timeout=90) as response:
                data = response.read()
            if digest:
                algorithm = "sha1" if len(digest) == 40 else "sha256"
                if hashlib.new(algorithm, data).hexdigest() != digest:
                    raise ValueError(f"Checksum mismatch for {url}")
            return data
        except (OSError, ValueError):
            if attempt == 2:
                print(f"Download failed: {url}", file=sys.stderr)
                raise
            time.sleep(2 ** attempt)


def artifact(lib):
    return fetch(lib["url"], lib["sha1"])


def maven(repo, group, name, version, dest):
    filename = f"{name}-{version}.jar"
    url = f"{repo}/{group.replace('.', '/')}/{name}/{version}/{filename}"
    dest.write_bytes(fetch(url, CHECKS[filename]))


def remap(client, libs, output):
    with tempfile.TemporaryDirectory() as tmp:
        work = Path(tmp)
        raw = work / "client.jar"
        raw.write_bytes(client)
        mappings = work / "mappings.tiny"
        url = f"{FABRIC}/net/fabricmc/intermediary/1.21.11/intermediary-1.21.11.jar"
        archive = work / "intermediary.jar"
        archive.write_bytes(fetch(url, fetch(url + ".sha1").decode().strip().split()[0]))
        with zipfile.ZipFile(archive) as jar:
            mappings.write_bytes(jar.read("mappings/mappings.tiny"))
        tools = [work / "remapper.jar", work / "mapping-io.jar"]
        maven(FABRIC, "net.fabricmc", "tiny-remapper", "0.14.0", tools[0])
        maven(FABRIC, "net.fabricmc", "mapping-io", "0.8.0", tools[1])
        cp = os.pathsep.join(map(str, tools + sorted(libs.glob("asm*.jar"))))
        subprocess.run(["java", "-cp", cp, "net.fabricmc.tinyremapper.Main",
                        raw, work / "classes", mappings, "official", "intermediary", "--ignoreConflicts"],
                       check=True)
        with zipfile.ZipFile(output, "w") as jar:
            for file in (work / "classes").rglob("*.class"):
                jar.write(file, file.relative_to(work / "classes"))


def prepare(version):
    if version not in VERSIONS:
        raise SystemExit(f"Unsupported version {version}")
    project = ROOT / version
    target = "26.1.2" if version in ("26.1", "26.1.1") else version
    if (project / "deps").exists():
        raise SystemExit(f"Refusing to replace existing {version}/deps")
    manifest = json.loads(fetch("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
    entry = next(v for v in manifest["versions"] if v["id"] == target)
    info = json.loads(artifact(entry))
    with tempfile.TemporaryDirectory(dir=project) as temp:
        deps = Path(temp) / "deps"
        libs = deps / "libs"
        libs.mkdir(parents=True)
        # Use the compile-time LWJGL API of the recovered V9 projects.
        libraries = [item["downloads"]["artifact"] for item in info["libraries"]
                     if item["name"].startswith(("com.google.", "com.mojang:", "org.joml:",
                                                 "org.slf4j:", "it.unimi.dsi:", "org.apache.",
                                                 "io.netty:", "org.jetbrains:", "org.jspecify:"))
                     and "artifact" in item.get("downloads", {})
                     and "native" not in item["name"]]

        def download(lib):
            (libs / Path(lib["path"]).name).write_bytes(artifact(lib))

        with ThreadPoolExecutor(max_workers=5) as pool:
            list(pool.map(download, libraries))
        for name in ("lwjgl", "lwjgl-glfw", "lwjgl-tinyfd", "lwjgl-opengl", "lwjgl-stb"):
            maven(CENTRAL, "org.lwjgl", name, "3.4.1", libs / (name + ".jar"))
        for name in ("asm", "asm-tree", "asm-analysis", "asm-commons", "asm-util"):
            maven(CENTRAL, "org.ow2.asm", name, "9.10.1", libs / (name + ".jar"))
        maven(FABRIC, "net.fabricmc", "fabric-loader", "0.20.1", libs / "loader.jar")
        maven(FABRIC, "net.fabricmc", "sponge-mixin", "0.17.2+mixin.0.8.7", libs / "mixin.jar")
        maven(FABRIC, "net.fabricmc.fabric-api", "fabric-api", VERSIONS[version], deps / "fabric-api.jar")
        game = deps / "minecraft.jar"
        client = artifact(info["downloads"]["client"])
        if version == "1.21.11":
            remap(client, libs, game)
        else:
            # Modrinth hosts the same pinned bytes without the Maven host's HTTP 403.
            (libs / "modmenu.jar").write_bytes(fetch(
                "https://cdn.modrinth.com/data/mOgUt4GM/versions/9PxiZuDD/modmenu-18.0.1.jar",
                CHECKS["modmenu-18.0.1.jar"]))
            game.write_bytes(client)
        deps.rename(project / "deps")


if __name__ == "__main__":
    prepare(sys.argv[1])

