#!/usr/bin/env python3
"""Bundle the exact 26.2 and 26.3 implementations using Fabric's nested-JAR resolver."""
import json
import sys
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

SUPPORTED = ("26.2", "26.3")

def manifest(jar):
    with ZipFile(jar) as z:
        return json.loads(z.read("fabric.mod.json"))

def write(z, name, data):
    info = ZipInfo(name, (1980, 1, 1, 0, 0, 0))
    info.compress_type = ZIP_DEFLATED
    info.external_attr = 0o644 << 16
    z.writestr(info, data)

def main():
    if len(sys.argv) != 4:
        raise SystemExit("Usage: package-universal.py 26.2.jar 26.3.jar output.jar")
    inputs = [Path(p) for p in sys.argv[1:3]]
    output = Path(sys.argv[3])
    manifests = [manifest(p) for p in inputs]
    if manifests[0]["version"] != manifests[1]["version"]:
        raise SystemExit("Implementation version mismatch")
    paths = [f"META-INF/jars/remembertories-{version}.jar" for version in SUPPORTED]
    for version, meta in zip(SUPPORTED, manifests):
        if meta["id"] != "remembertories" or meta["depends"]["minecraft"] != version:
            raise SystemExit(f"Unexpected implementation identity for {version}")
    version = manifests[0]["version"]
    outer = {
        "schemaVersion": 1,
        "id": "remembertories_distribution",
        "name": "Remembertories Distribution",
        "description": "Selects the compatible Remembertories implementation using Fabric Loader.",
        "version": version,
        "environment": "client",
        "license": manifests[0]["license"],
        "depends": {
            "fabricloader": ">=0.20.1",
            "minecraft": list(SUPPORTED),
            "java": ">=25",
            "remembertories": version,
            "fabric-api": "*",
        },
        "jars": [{"file": path} for path in paths],
        "custom": {"modmenu": {"badges": ["library"]}},
    }
    output.parent.mkdir(parents=True, exist_ok=True)
    with ZipFile(output, "w") as z:
        write(z, "fabric.mod.json", json.dumps(outer, indent=2).encode())
        write(z, "LICENSE", (Path(__file__).resolve().parent.parent / "LICENSE").read_bytes())
        for path, jar in zip(paths, inputs):
            write(z, path, jar.read_bytes())
    print(output)

if __name__ == "__main__":
    main()
