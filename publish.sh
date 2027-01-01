#!/usr/bin/env bash
# Publishes a release of KTS (kts-core, kts-kotlin, kts-remap and its Gradle plugin) to maven.macrofocus.com, with
# reposilite.user and reposilite.password: README.md, "Publishing".
#
#   ./publish.sh
#
# Run on a Mac with Apple silicon, so that every target is in the release: Kotlin/Native builds the Linux, Windows,
# macOS and iOS klibs only there, and the repository never takes a version twice (no target added later). The tests are
# not run here (-PisProduction): run ./gradlew check and :kts-core:jtsCompat first.
set -euo pipefail
cd "$(dirname "$0")"

if [ $# -ne 0 ]; then
  echo "usage: $0 (no argument: maven.macrofocus.com is the only repository)" >&2
  exit 2
fi
if [ "$(uname -s)/$(uname -m)" != "Darwin/arm64" ]; then
  echo "Run on a Mac with Apple silicon: the native targets of KTS are built there only" >&2
  exit 1
fi
version=$(sed -n 's/^version = "\(.*\)"$/\1/p' build.gradle.kts)
for f in kts-core/build.gradle.kts kts-kotlin/build.gradle.kts kts-remap/build.gradle.kts; do
  grep -q "^version = \"$version\"$" "$f" || { echo "$f is not at version $version" >&2; exit 1; }
done
case "$version" in *-SNAPSHOT) echo "Not a release: $version" >&2; exit 1 ;; esac
task=publishAllPublicationsToMacrofocusRepository
echo "KTS $version: $task"

./gradlew -PktsTargetiOS=true -PisProduction --no-configuration-cache ":kts-core:$task" ":kts-kotlin:$task"
(cd kts-remap && ../gradlew --no-configuration-cache "$task")
