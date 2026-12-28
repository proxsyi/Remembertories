#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
version="${1:-26.2}"
case "$version" in 26.2|26.3) ;; *) echo "Unsupported Minecraft version" >&2; exit 2;; esac
fixture="$(mktemp -d)"
trap 'rm -rf "$fixture"' EXIT
cp -R "$root"/{gradle,src,gradlew,gradlew.bat,gradle.properties,settings.gradle,build.gradle} "$fixture/"
cp "$root/tests/DropRegression.java" "$fixture/src/client/java/com/proxsyi/remembertories/"
python3 - "$fixture/src/main/resources/fabric.mod.json" <<'PY'
import json,sys
p=sys.argv[1]
with open(p) as f: d=json.load(f)
d["entrypoints"]["fabric-client-gametest"]=["com.proxsyi.remembertories.DropRegression"]
with open(p,"w") as f: json.dump(d,f)
PY
printf "\ntasks.named('runClient', JavaExec) { jvmArgs '-Dfabric.client.gametest=true', '-Xmx2G' }\n" >>"$fixture/build.gradle"
cd "$fixture"
./gradlew runClient -Pminecraft_version="$version" --offline | tee "$fixture/drop-regression.log"
grep -q "DROP REGRESSION VERIFIED" "$fixture/drop-regression.log"
