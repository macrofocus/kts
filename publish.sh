#!/usr/bin/env bash
# Publishes a release of KTS (kts-core, kts-kotlin, kts-remap and its Gradle plugin): README.md, "Publishing".
#
#   ./publish.sh macrofocus   to maven.macrofocus.com (reposilite.user, reposilite.password)
#   ./publish.sh central      to Maven Central: one deployment per build (kts, kts-remap), to check and publish by hand
#                             on https://central.sonatype.com/publishing/deployments (mavenCentralUsername,
#                             mavenCentralPassword, the key signing.gnupg.*)
#   ./publish.sh all          both, Maven Central last
#
# Run on a Mac with Apple silicon, so that every target is in the release: Kotlin/Native builds the Linux, Windows,
# macOS and iOS klibs only there, and Maven Central never takes a version twice (no target added later). The tests are
# not run here (-PisProduction): run ./gradlew check and :kts-core:jtsCompat first.
set -euo pipefail
cd "$(dirname "$0")"

where="${1:-}"
case "$where" in
  macrofocus) tasks=(publishAllPublicationsToMacrofocusRepository) ;;
  central) tasks=(publishToMavenCentral) ;;
  all) tasks=(publishAllPublicationsToMacrofocusRepository publishToMavenCentral) ;;
  *) echo "usage: $0 macrofocus|central|all" >&2; exit 2 ;;
esac

if [ "$(uname -s)/$(uname -m)" != "Darwin/arm64" ]; then
  echo "Run on a Mac with Apple silicon: the native targets of KTS are built there only" >&2
  exit 1
fi
version=$(sed -n 's/^version = "\(.*\)"$/\1/p' build.gradle.kts)
for f in kts-core/build.gradle.kts kts-kotlin/build.gradle.kts kts-remap/build.gradle.kts; do
  grep -q "^version = \"$version\"$" "$f" || { echo "$f is not at version $version" >&2; exit 1; }
done
case "$version" in *-SNAPSHOT) echo "Not a release: $version" >&2; exit 1 ;; esac
echo "KTS $version: ${tasks[*]}"

flags=(-PktsTargetiOS=true -PisProduction --no-configuration-cache)
for task in "${tasks[@]}"; do
  ./gradlew "${flags[@]}" ":kts-core:$task" ":kts-kotlin:$task"
  (cd kts-remap && ../gradlew --no-configuration-cache "$task")
done

if [[ " ${tasks[*]} " == *" publishToMavenCentral "* ]]; then
  echo "Uploaded to Maven Central. Check the two deployments (kts, kts-remap) at"
  echo "  https://central.sonatype.com/publishing/deployments"
  echo "and press Publish on each: org.macrofocus:kts-core:$version is on repo1.maven.org some minutes later."
fi
