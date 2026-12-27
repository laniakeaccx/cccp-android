#!/usr/bin/env bash
# Builds the Cortex Command Android launcher. The glibc runtime (glibc, SDL, drivers) comes from the
# official Pocket Foundry 0.9.7 APK and is retargeted to this app's id; the launcher itself is built from source.
# Needs: git, curl, unzip, JDK 17+ (JAVA_HOME), Android SDK (ANDROID_HOME or sdk.dir in local.properties).
set -euo pipefail
root=$(cd "$(dirname "$0")" && pwd)
# Termux:X11's CMake does not quote compiler paths; spaces break the native build.
case "$root" in
  *" "*) echo "This folder's path contains a space: $root" >&2
         echo "Move it somewhere without spaces (and delete third_party/termux-x11/lorie/.cxx), then run again." >&2
         exit 1 ;;
esac

tag=v0.9.7
apk_sha256=f1e95114bbaf9a33bccec2c8ed1122b70be3640563f40a784490f005b91aec35
apk_url=https://github.com/JulioFerrero/pocket-foundry/releases/download/$tag/pocket-foundry-0.9.7.apk
# The runtime has the app id baked into its files (/data/data/dev.pocketfoundry/files/usr/...).
# "dev.pocketfoundry" is 17 characters, so only a 17-character id can replace it byte for byte.
export CCCP_APP_ID=${CCCP_APP_ID:-dev.cortexcommand}
if [ "$CCCP_APP_ID" != dev.pocketfoundry ] && [ "${#CCCP_APP_ID}" -ne 17 ]; then
  echo "CCCP_APP_ID must be dev.pocketfoundry or have exactly 17 characters (got ${#CCCP_APP_ID}: $CCCP_APP_ID)" >&2
  exit 1
fi
target=${1:-:app:assembleDebug}
cd "$root"

# 1. Termux:X11 (submodule) with Pocket Foundry's patches. Retry: the submodule pulls many repositories.
for attempt in 1 2 3 4 5; do
  tools/setup.sh && break
  [ "$attempt" = 5 ] && { echo "setup.sh failed 5 times; check the network" >&2; exit 1; }
  echo "setup.sh failed (attempt $attempt of 5), retrying in 10 s"
  sleep 10
done

# An interrupted submodule update can leave a submodule whose HEAD is right but whose files are missing.
x11=third_party/termux-x11
git -C "$x11" submodule foreach --quiet 'if [ -z "$(ls -A | grep -v "^\.git$")" ]; then echo "$sm_path"; fi' |
  while read -r empty; do
    echo "submodule $empty is empty, checking it out again"
    git -C "$x11" submodule update --init --force --depth 1 "$empty"
  done

# 2. Runtime assets from the release APK.
apk=$root/pocket-foundry-0.9.7.apk
if [ ! -f "$apk" ]; then curl -fL -o "$apk" "$apk_url"; fi
echo "$apk_sha256  $apk" | sha256sum -c -
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
unzip -q -o "$apk" 'assets/runtime.*' 'assets/drivers/*' 'lib/arm64-v8a/libld-linux.so' -d "$tmp"
out=runtime/out/apk
rm -rf "$out"
mkdir -p "$out/assets" "$out/jniLibs/arm64-v8a"
cp -r "$tmp"/assets/* "$out/assets/"
if [ "$CCCP_APP_ID" != dev.pocketfoundry ]; then
  python3 tools/retarget-runtime.py "$out/assets" dev.pocketfoundry "$CCCP_APP_ID"
fi
cp "$tmp/lib/arm64-v8a/libld-linux.so" "$out/jniLibs/arm64-v8a/"

# 3. Gradle (not tools/build.sh: that one expects a locally built runtime).
if [ ! -f local.properties ] && [ -n "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}" ]; then
  echo "sdk.dir=${ANDROID_HOME:-$ANDROID_SDK_ROOT}" > local.properties
fi
./gradlew "$target"
find app/build/outputs/apk -name '*.apk' -print
