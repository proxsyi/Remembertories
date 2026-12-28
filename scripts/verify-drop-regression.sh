#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
version="${1:-26.2}"
case "$version" in 26.2|26.3) ;; *) echo "Unsupported Minecraft version" >&2; exit 2;; esac
fixture="$(mktemp -d)"
trap 'rm -rf "$fixture"' EXIT
cp -R "$root"/{gradle,src,gradlew,gradlew.bat,gradle.properties,settings.gradle,build.gradle} "$fixture/"
if [[ $# -gt 1 ]]; then
    # Release verification loads only the exact packaged universal mod; test code
    # is a separate mod compiled against the selected inner binary, not source.
    mkdir -p "$fixture/run/mods"
    cp "$2" "$fixture/run/mods/remembertories-universal.jar"
    python3 - "$fixture" "$version" <<'PY'
import json, pathlib, shutil, sys, zipfile
root = pathlib.Path(sys.argv[1])
version = sys.argv[2]
jar = root / "run/mods/remembertories-universal.jar"
with zipfile.ZipFile(jar) as z:
    (root / "fixture-compile.jar").write_bytes(z.read(f"META-INF/jars/remembertories-{version}.jar"))
shutil.rmtree(root / "src")
(root / "src/client/java/com/proxsyi/remembertories").mkdir(parents=True)
resources = root / "src/main/resources"
resources.mkdir(parents=True)
(resources / "fabric.mod.json").write_text(json.dumps({
    "schemaVersion": 1, "id": "remembertories_release_fixture", "version": "1",
    "environment": "client",
    "entrypoints": {"fabric-client-gametest": ["com.proxsyi.remembertories.DropRegression"]},
    "depends": {"remembertories": "*", "fabric-api": "*"},
}))
build = root / "build.gradle"
source = build.read_text()
source = source.replace("remembertories {", "remembertories_release_fixture {")
source = source.replace("dependencies {", "dependencies {\n    clientCompileOnly files('fixture-compile.jar')", 1)
build.write_text(source)
PY
    # Assert the loader selected the original implementation ID for this exact game.
    python3 - "$fixture" "$version" <<'PY'
import pathlib,sys
p=pathlib.Path(sys.argv[1])/"src/client/java/ReleaseJarCheck.java"
p.write_text("""package com.proxsyi.remembertories;
import net.fabricmc.loader.api.FabricLoader;
public final class ReleaseJarCheck {
    public static void check() {
        var l=FabricLoader.getInstance();
        var actual=l.getModContainer("remembertories").orElseThrow();
        var bundle=l.getModContainer("remembertories_distribution").orElseThrow();
        if(actual.getContainingMod().orElseThrow()!=bundle)throw new AssertionError("Expected nested implementation");
        var minecraft=actual.getMetadata().getDependencies().stream()
            .filter(d->d.getModId().equals("minecraft")).findFirst().orElseThrow();
        if(!minecraft.matches(l.getModContainer("minecraft").orElseThrow().getMetadata().getVersion()))
            throw new AssertionError("Selected incompatible implementation");
        if(l.getEntrypointContainers("client",net.fabricmc.api.ClientModInitializer.class).stream()
            .filter(e->e.getProvider().getMetadata().getId().equals("remembertories")).count()!=1)
            throw new AssertionError("Expected one client initializer");
        System.out.println("PACKAGED REMEMBERTORIES VERIFIED "+l.getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString());
    }
}
""")
PY
else
    python3 - "$fixture/src/main/resources/fabric.mod.json" <<'PY'
import json,sys
p=sys.argv[1]
with open(p) as f: d=json.load(f)
d["entrypoints"]["fabric-client-gametest"]=["com.proxsyi.remembertories.DropRegression"]
with open(p,"w") as f: json.dump(d,f)
PY
fi
cp "$root/tests/DropRegression.java" "$fixture/src/client/java/com/proxsyi/remembertories/"
if [[ $# -gt 1 ]]; then
    python3 - "$fixture/src/client/java/com/proxsyi/remembertories/DropRegression.java" <<'PY'
from pathlib import Path
import sys
p=Path(sys.argv[1]);s=p.read_text()
s=s.replace("public void runTest(ClientGameTestContext c){","public void runTest(ClientGameTestContext c){\n ReleaseJarCheck.check();",1)
p.write_text(s)
PY
fi
printf "\ntasks.named('runClient', JavaExec) { jvmArgs '-Dfabric.client.gametest=true', '-Xmx2G' }\n" >>"$fixture/build.gradle"
cd "$fixture"
./gradlew runClient -Pminecraft_version="$version" --offline | tee "$fixture/drop-regression.log"
grep -q "DROP REGRESSION VERIFIED" "$fixture/drop-regression.log"
if [[ $# -gt 1 ]]; then grep -q "PACKAGED REMEMBERTORIES VERIFIED $version" "$fixture/drop-regression.log"; fi
