#!/usr/bin/env bash
# Packs out/cccp (bin/, lib/, Data/) into the archive the app imports: a .tar.xz whose single top folder is stripped.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/.." && pwd)
out=${CCCP_OUT:-$root/out}
[ -x "$out/cccp/bin/CortexCommand" ] || { echo "Build the game first: ./game/build.sh"; exit 1; }
cd "$out"
XZ_OPT="-6 -T0" tar -cJf "$root/cccp-android-game.tar.xz" cccp
ls -la "$root/cccp-android-game.tar.xz"
echo "Put it on the phone, e.g.: adb push cccp-android-game.tar.xz /sdcard/Download/"
