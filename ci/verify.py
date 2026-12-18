"""Reject incomplete or incorrectly packaged release artifacts."""
import json
import hashlib
import sys
import zipfile
from pathlib import Path


def verify(version):
    project = Path(version)
    file = project / "build/libs" / f"SpotifyCraft-Ribbon-{version}.jar"
    with zipfile.ZipFile(file) as jar:
        names = set(jar.namelist())
        if jar.testzip() or len(names) != len(jar.namelist()):
            raise ValueError("Corrupt or duplicate JAR entry")
        metadata = jar.read("fabric.mod.json")
        if metadata != (project / "src/main/resources/fabric.mod.json").read_bytes():
            raise ValueError("Wrong Fabric descriptor")
        mod = json.loads(metadata)
        required = {mod["accessWidener"], mod["icon"], "neonlyrics.mixins.json"}
        required.update(item["file"] for item in mod["jars"])
        if mod["depends"]["minecraft"] != version:
            raise ValueError("Minecraft target does not match the selected project")
        for entries in mod["entrypoints"].values():
            required.update(entry.replace(".", "/") + ".class" for entry in entries)
        for item in mod["jars"]:
            path = item["file"]
            original = Path("shared/resources") / path
            if hashlib.sha256(jar.read(path)).digest() != hashlib.sha256(original.read_bytes()).digest():
                raise ValueError(f"Changed bundled dependency: {path}")
        if required - names:
            raise ValueError(f"Missing files: {required - names}")
        if any(n.startswith(("net/minecraft/", "com/mojang/")) for n in names):
            raise ValueError("Minecraft classes must not be distributed")
        if {n for n in names if n.endswith(".jar")} != {j["file"] for j in mod["jars"]}:
            raise ValueError("Unexpected bundled dependency")
        expected = 65 if version == "1.21.11" else 69
        for name in names:
            if name.endswith(".class") and int.from_bytes(jar.read(name)[6:8], "big") != expected:
                raise ValueError(f"Wrong Java target for {name}")
    print(f"Verified {file}")


if __name__ == "__main__":
    verify(sys.argv[1])

