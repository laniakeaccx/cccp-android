# Debian 13 (trixie) arm64: gcc 14, meson 1.7, glibc 2.41 -- the same family Pocket Foundry's runtime is built from.
# The binary built here runs on the runtime's glibc 2.44 / libstdc++ (GLIBCXX_3.4.33): newer glibc is backward compatible.
FROM debian:13
ENV DEBIAN_FRONTEND=noninteractive
RUN apt-get update && apt-get install -y --no-install-recommends \
      build-essential ninja-build meson cmake pkg-config python3 git ca-certificates patchelf xz-utils file \
      libgl-dev libegl-dev \
      libx11-dev libxext-dev libxi-dev libxcursor-dev libxrandr-dev libxfixes-dev libxss-dev libxtst-dev \
      libxrender-dev libxkbcommon-dev \
      libflac-dev libogg-dev liblz4-dev libminizip-dev libtbb-dev libpng-dev zlib1g-dev \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /src
