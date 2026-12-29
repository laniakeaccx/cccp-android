# Cortex Command для Android

[English](README.md) | **Русский**

**Порт сделан с помощью ИИ.**

Неофициальный порт [Cortex Command Community Project](https://github.com/cortex-command-community/Cortex-Command-Community-Project)
на Android (aarch64). Приложение — основанный на [Pocket Foundry](https://github.com/JulioFerrero/pocket-foundry) 0.9.7
лаунчер под GPL-3.0; игра собирается из исходников CCCP под glibc и запускается в glibc-рантайме из релизного APK
Pocket Foundry. Проверяется на Google Pixel 7 (Mali-G710).

Проект не связан с авторами Cortex Command и Pocket Foundry. Исходники игры и сторонних компонентов распространяются
под их собственными лицензиями.

## Скриншоты

| Лаунчер | Главное меню |
|---|---|
| ![Лаунчер](docs/screenshots/launcher.jpg) | ![Главное меню](docs/screenshots/main-menu.jpg) |
| **Загрузка** | **Игра** |
| ![Загрузка](docs/screenshots/loading.jpg) | ![Игра](docs/screenshots/gameplay.jpg) |

## Состояние

| Что | Как |
|---|---|
| Phone's Vulkan | работает, используйте его |
| Phone's OpenGL ES (MobileGlues) | **чёрный экран** при идущей игре и звуке, причина не найдена |
| Экранный геймпад | два стика, огонь на LT, круговое меню на RT, крестовина на 4 направления |
| Касания в меню игры | покупка, инвентарь, выбор объектов: тап в режиме геймпада (на телефоне ещё не проверено) |

## Сборка

Нужно на ПК: Docker и binfmt для arm64 (Arch: `qemu-user-static qemu-user-static-binfmt`), git, curl, unzip,
GNU patch, Python 3, JDK 17+, Android SDK (`ANDROID_HOME` или `sdk.dir` в `local.properties`). В пути к проекту не
должно быть пробелов.

```sh
./game/build.sh          # игра: клонирует CCCP на закреплённом коммите в cccp/, результат в out/cccp/
./game/package-game.sh   # out/cccp -> cccp-android-game.tar.xz
./build-apk.sh           # приложение: app/build/outputs/apk/debug/app-debug.apk
./build-apk.sh :app:assembleRelease  # подписанный release: app/build/outputs/apk/release/app-release.apk
```

Под qemu первая сборка игры долгая. Повторная пересобирает только изменённое, `CLEAN=1 ./game/build.sh` начинает с
нуля. `NO_AUDIO_SHIM=1 ./game/build.sh` собирает без звукового плагина.

`build-apk.sh` сам подтягивает `third_party/termux-x11` с патчами из `third_party/patches/`, скачивает и проверяет
SHA-256 релизный APK Pocket Foundry 0.9.7, забирает из него glibc-рантайм и драйверы, переводит их на `dev.cortexcommand`
и собирает APK. Другой id приложения можно задать через `CCCP_APP_ID` (ровно 17 символов).

## GitHub Actions

Workflow `.github/workflows/apk.yml` собирает APK на серверах GitHub:

- каждый push в `main` и каждый pull request собирают лаунчер и загружают APK артефактом `cccp-android-release`
  в раздел **Artifacts** запуска;
- **Actions → Build APK → Run workflow** запускает сборку вручную;
- push нового тега `v*` (например, `git tag v0.9.7-android && git push origin v0.9.7-android`) собирает APK и создаёт
  GitHub Release с прикреплённым `cccp-android-<tag>.apk` и автоматически сгенерированными заметками.

Workflow устанавливает JDK 17 и нужные пакеты Android SDK, затем запускает `./build-apk.sh :app:assembleRelease`.
Release APK подписывается ключом из секретов репозитория `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`,
`ANDROID_KEY_ALIAS` и `ANDROID_KEY_PASSWORD`; pull request из форков собираются без подписи, так как секреты им
недоступны. Архив игры по-прежнему собирается локально через `./game/build.sh` и `./game/package-game.sh` и в
APK-workflow не входит.

## Установка

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb push cccp-android-game.tar.xz /sdcard/Download/
```

В приложении: **Settings → Import game**, выбрать архив. Перед повторным импортом или удалением приложения
сохраните копию `Userdata` через кнопку **Files**.

После изменений в `game/patches/` нужны `./game/build.sh`, `./game/package-game.sh` и новый импорт. После изменений в
`app/` — только `./build-apk.sh`.

## Управление

| Кнопка | Действие |
|---|---|
| Левый стик | движение, прыжок вверх, присед вниз |
| Правый стик | прицел |
| LT | огонь / использовать; полуавтоматы стреляют раз за нажатие |
| RT | круговое меню |
| X | прицельный режим, в меню также подтверждение |

Огонь переносится на LT сам, только если стоит раскладка по умолчанию (R. Trigger / L. Trigger). Свою раскладку
игра сохраняет; менять её в **Settings → Input**.

## Что где

| Путь | Зачем |
|---|---|
| `app/`, `gradle/`, `build.gradle`, `settings.gradle`, `gradlew` | Android-приложение |
| `game/Dockerfile`, `game/build.sh`, `game/build-in-container.sh` | сборка игры в arm64 Debian 13, коммит CCCP закреплён в `game/build.sh` |
| `game/package-game.sh` | упаковка `out/cccp` в `cccp-android-game.tar.xz` |
| `game/patches/` | правки CCCP: aarch64, ввод Android, касания в меню, ожидание размера экрана |
| `game/audio-shim/` | вывод FMOD через SDL |
| `game/runtime-libs.txt` | библиотеки, которые уже есть в рантайме и не бандлятся в игру |
| `tools/setup.sh` | инициализация Termux:X11 и применение патчей из `third_party/patches/` |
| `tools/retarget-runtime.py` | замена id `dev.pocketfoundry` в рантайме на id приложения |
| `tools/mkfont.py` | генерация TTF-шрифтов лаунчера из PNG-шрифтов CCCP |
| `runtime/`, `third_party/` | исходники рантайма (glibc, Mesa, SDL, MobileGlues, Termux:X11) и патчи к ним |
| `build-apk.sh` | сборка APK из этого репозитория |
| `.github/workflows/apk.yml` | GitHub Actions: сборка APK и публикация релизов по тегам `v*` |
| `.github/ISSUE_TEMPLATE/1-bug.yml` | форма бага, которую открывает кнопка Report |
| `docs/screenshots/` | скриншоты лаунчера и игры |

## Отчёты и данные

Приложение не отправляет логи и статистику на серверы Pocket Foundry. Кнопка **Logs → Report → GitHub** копирует
логи в буфер обмена и открывает форму issue в этом репозитории. Список драйверов для `Settings → Driver` по-прежнему
загружается из открытого каталога `pocket-foundry-drivers` на GitHub.

## Если что-то не так

- `setup.sh failed`, нет `third_party/patches`: выполните `git submodule update --init` и повторите `./build-apk.sh`.
- Игра падает или чёрный экран: включите **Detailed logs**, скопируйте логи кнопкой **Copy** и приложите
  `LogConsole.txt` (через **Files**).
- Старый APK Pocket Foundry и это приложение используют разные ключи подписи, поэтому перед установкой удалите
  исходный Pocket Foundry, если он установлен.
