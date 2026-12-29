# Cortex Command for Android

**English** | [Русский](README.ru.md)

**This port was made with AI assistance.**

An unofficial port of [Cortex Command Community Project](https://github.com/cortex-command-community/Cortex-Command-Community-Project)
to Android (aarch64). The app is a GPL-3.0 launcher based on [Pocket Foundry](https://github.com/JulioFerrero/pocket-foundry) 0.9.7;
the game is built from CCCP sources against glibc and runs on the glibc runtime from Pocket Foundry's release APK.
Tested on Google Pixel 7 (Mali-G710).

This project is not affiliated with the authors of Cortex Command or Pocket Foundry. Game and third-party sources are
distributed under their own licenses.

## Screenshots

| Launcher | Main menu |
|---|---|
| ![Launcher](docs/screenshots/launcher.jpg) | ![Main menu](docs/screenshots/main-menu.jpg) |
| **Loading** | **Gameplay** |
| ![Loading](docs/screenshots/loading.jpg) | ![Gameplay](docs/screenshots/gameplay.jpg) |

## Status

| Item | Status |
|---|---|
| Phone's Vulkan | works, use it |
| Phone's OpenGL ES (MobileGlues) | **black screen** during gameplay with audio; cause unknown |
| On-screen gamepad | dual sticks, fire on LT, pie menu on RT, 4-way d-pad |
| Touch in game menus | buying, inventory, object selection: tap in gamepad mode (not yet tested on a phone) |

## Building

Requirements on the PC: Docker and arm64 binfmt (on Arch: `qemu-user-static qemu-user-static-binfmt`), git, curl, unzip,
GNU patch, Python 3, JDK 17+, Android SDK (`ANDROID_HOME` or `sdk.dir` in `local.properties`). The project path must not
contain spaces.

```sh
./game/build.sh          # game: clones CCCP at the pinned commit into cccp/, output in out/cccp/
./game/package-game.sh   # out/cccp -> cccp-android-game.tar.xz
./build-apk.sh           # app: app/build/outputs/apk/debug/app-debug.apk
./build-apk.sh :app:assembleRelease  # signed release: app/build/outputs/apk/release/app-release.apk
```

Under qemu the first game build is slow. Subsequent builds only rebuild what changed; `CLEAN=1 ./game/build.sh` starts
from scratch. `NO_AUDIO_SHIM=1 ./game/build.sh` builds without the audio plugin.

`build-apk.sh` initializes `third_party/termux-x11` and applies patches from `third_party/patches/`, downloads and verifies
the SHA-256 of the Pocket Foundry 0.9.7 release APK, extracts its glibc runtime and drivers, retargets them to
`dev.cortexcommand`, and builds the APK. A different app id can be passed via `CCCP_APP_ID` (exactly 17 characters).

## GitHub Actions

The `.github/workflows/apk.yml` workflow builds the APK on GitHub's runners:

- every push to `main` and every pull request builds the launcher and uploads the APK as the `cccp-android-release`
  artifact in the run's **Artifacts** section;
- **Actions → Build APK → Run workflow** starts a build manually;
- pushing a new `v*` tag (for example `git tag v0.9.7-android && git push origin v0.9.7-android`) builds the APK and
  creates a GitHub Release with `cccp-android-<tag>.apk` attached and generated notes.

The workflow installs JDK 17 and the required Android SDK packages, then runs `./build-apk.sh :app:assembleRelease`.
The release APK is signed with the key from the `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`,
`ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD` repository secrets; pull requests from forks are built unsigned because
secrets are not available there. The game archive is still built locally with `./game/build.sh` and
`./game/package-game.sh`; it is not part of the APK workflow.

## Installing

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb push cccp-android-game.tar.xz /sdcard/Download/
```

In the app: **Settings → Import game**, then pick the archive. Before importing again or uninstalling the app, back up
`Userdata` with the **Files** button.

After changes in `game/patches/`, run `./game/build.sh`, `./game/package-game.sh`, and import the game again. After
changes in `app/`, only `./build-apk.sh` is needed.

## Controls

| Button | Action |
|---|---|
| Left stick | movement, push up to jump, push down to crouch |
| Right stick | aim |
| LT | fire / use; semi-automatic weapons fire once per press |
| RT | pie menu |
| X | aim mode; also confirms in menus |

Fire is moved to LT automatically only when the default layout (R. Trigger / L. Trigger) is active. The game keeps
custom layouts; change them in **Settings → Input**.

## Repository layout

| Path | Purpose |
|---|---|
| `app/`, `gradle/`, `build.gradle`, `settings.gradle`, `gradlew` | Android app |
| `game/Dockerfile`, `game/build.sh`, `game/build-in-container.sh` | game build in arm64 Debian 13; CCCP commit pinned in `game/build.sh` |
| `game/package-game.sh` | packs `out/cccp` into `cccp-android-game.tar.xz` |
| `game/patches/` | CCCP changes: aarch64, Android input, menu touches, waiting for screen size |
| `game/audio-shim/` | FMOD output through SDL |
| `game/runtime-libs.txt` | libraries already provided by the runtime and not bundled into the game |
| `tools/setup.sh` | initializes Termux:X11 and applies patches from `third_party/patches/` |
| `tools/retarget-runtime.py` | replaces the `dev.pocketfoundry` id in the runtime with the app id |
| `tools/mkfont.py` | generates launcher TTF fonts from CCCP's PNG fonts |
| `runtime/`, `third_party/` | runtime sources (glibc, Mesa, SDL, MobileGlues, Termux:X11) and their patches |
| `build-apk.sh` | builds the APK from this repository |
| `.github/workflows/apk.yml` | GitHub Actions: builds the APK and publishes releases on `v*` tags |
| `.github/ISSUE_TEMPLATE/1-bug.yml` | bug report form opened by the Report button |
| `docs/screenshots/` | screenshots of the launcher and game |

## Reports and data

The app does not send logs or statistics to Pocket Foundry servers. **Logs → Report → GitHub** copies the logs to the
clipboard and opens the issue form in this repository. The driver list for **Settings → Driver** is still loaded from
the public `pocket-foundry-drivers` catalog on GitHub.

## Troubleshooting

- `setup.sh failed` or `third_party/patches` is missing: run `git submodule update --init` and retry `./build-apk.sh`.
- The game crashes or shows a black screen: enable **Detailed logs**, use the **Copy** button to copy the logs, and attach
  `LogConsole.txt` (via **Files**).
- The old Pocket Foundry APK and this app are signed with different keys, so uninstall Pocket Foundry before installing
  this app if it is installed.
