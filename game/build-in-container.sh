#!/usr/bin/env bash
set -euo pipefail
cd /src

if [ "${NO_AUDIO_SHIM:-0}" != 1 ]; then
  python3 /work/game/audio-shim/apply.py /src
fi

# Source fixes for aarch64 (x86-only CPUID code). Idempotent.
python3 /work/game/patches/aarch64-portability.py /src
python3 /work/game/patches/imgui-use-glad.py /src
python3 /work/game/patches/android-input-mode.py /src
python3 /work/game/patches/android-touch-menus.py /src
python3 /work/game/patches/android-display-wait.py /src
python3 /work/game/patches/android-default-resolution.py /src
python3 /work/game/patches/android-game-log-markers.py /src

# The build dir lives in the mounted checkout, so a rerun only rebuilds what changed. CLEAN=1 starts over.
if [ "${CLEAN:-0}" = 1 ]; then rm -rf build; fi
if [ ! -f build/build.ninja ]; then
  # LTO off, plain release. FP flags for determinism are already in meson.build.
  # Do NOT pass -Dtracy_enable=false: the tracy subproject's option "yields" to ours, so that builds libtracy
  # empty while the game still references tracy::* (link fails). Tracy is on-demand: ~free unless a profiler connects.
  meson setup build --buildtype=release -Db_lto=false
else
  # A build dir from an earlier run may have tracy_enable=false; put it back (no-op if already true).
  meson configure build -Dtracy_enable=true
fi
# -k 0: keep going after a failure so one run lists every file that fails to build.
ninja -C build -k 0

OUT=/out/cccp
rm -rf "$OUT"
mkdir -p "$OUT/bin" "$OUT/lib"
cp build/CortexCommand "$OUT/bin/"

# FMOD for arm64 (needs only libc/libstdc++/libm/libgcc_s, all in the runtime)
cp -a external/lib/linux/arm64/libfmod.so* "$OUT/lib/"

# Bundle every shared dependency the Pocket Foundry runtime does NOT already carry.
# glibc's own libraries must never be copied: the runtime has its own glibc 2.44.
deny='^(libc|libm|libpthread|libdl|librt|libutil|libresolv|libanl|libmvec|libnss_.*|libthread_db)\.so|^ld-linux'
bundle() {
  local f=$1
  ldd "$f" | awk '/=> \//{print $3}' | while read -r lib; do
    base=$(basename "$lib")
    if grep -qx "$base" /work/game/runtime-libs.txt; then continue; fi
    if [[ $base =~ $deny ]]; then continue; fi
    if [ ! -e "$OUT/lib/$base" ]; then
      cp -L "$lib" "$OUT/lib/$base"
      echo "bundled $base"
      bundle "$OUT/lib/$base"
    fi
  done
}
bundle "$OUT/bin/CortexCommand"
bundle "$OUT/lib/libfmod.so.13.20"

# RUNPATH: binary finds ../lib, bundled libs find each other.
patchelf --set-rpath '$ORIGIN/../lib' "$OUT/bin/CortexCommand"
for so in "$OUT"/lib/*.so*; do [ -L "$so" ] || patchelf --set-rpath '$ORIGIN' "$so" 2>/dev/null || true; done

# Game data (369 MB). The game resolves Data/, Mods/, Userdata/ and its logs relative to the working directory.
cp -a Data "$OUT/Data"

echo "--- result"
file "$OUT/bin/CortexCommand"
readelf -d "$OUT/bin/CortexCommand" | grep -E 'NEEDED|RUNPATH'
ls -la "$OUT/lib"
