#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"
version="$(sed -n 's/^mod_version=//p' gradle.properties)"
if [[ -z "$version" ]]; then echo "Missing mod_version" >&2; exit 2; fi
for target in 26.2 26.3; do
    ./gradlew -Pminecraft_version="$target" check build "$@"
done
python3 scripts/package-universal.py \
    "build/26.2/libs/remembertories-26.2-$version.jar" \
    "build/26.3/libs/remembertories-26.3-$version.jar" \
    "build/universal/remembertories-$version.jar"
