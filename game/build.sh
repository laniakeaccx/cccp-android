#!/usr/bin/env bash
# Builds the Cortex Command Community Project for aarch64-glibc inside an arm64 Debian 13 container.
# Needs: docker + arm64 binfmt (Arch: qemu-user-static qemu-user-static-binfmt, or
#        docker run --privileged --rm tonistiigi/binfmt --install arm64), git.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/.." && pwd)
src=${CCCP_SRC:-$root/cccp}
out=${CCCP_OUT:-$root/out}
repo=https://github.com/cortex-command-community/Cortex-Command-Community-Project.git
# Patches in game/patches are tested against this upstream commit; keep it pinned for reproducible builds.
commit=d2a095380a96f132f93d05c561fff2a9f34b924c

if [ ! -e /proc/sys/fs/binfmt_misc/qemu-aarch64 ] && [ "$(uname -m)" != aarch64 ]; then
  echo "warning: no qemu-aarch64 binfmt entry found; the arm64 container may not start." >&2
fi
if [ ! -d "$src/.git" ]; then
  mkdir -p "$src"
  git -C "$src" init -q
  git -C "$src" remote add origin "$repo"
fi
if ! git -C "$src" cat-file -e "$commit^{commit}" 2>/dev/null; then
  git -C "$src" fetch --depth 1 origin "$commit"
fi
git -C "$src" checkout --quiet --detach "$commit"

mkdir -p "$out"
docker build --platform linux/arm64 -t cccp-android-build "$here"
docker run --rm --platform linux/arm64 \
  -e NO_AUDIO_SHIM="${NO_AUDIO_SHIM:-0}" \
  -e CLEAN="${CLEAN:-0}" \
  -v "$src":/src -v "$root":/work:ro -v "$out":/out \
  cccp-android-build bash /work/game/build-in-container.sh
echo "Done: $out/cccp (bin/, lib/, Data/)"
