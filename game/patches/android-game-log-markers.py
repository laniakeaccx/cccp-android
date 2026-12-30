#!/usr/bin/env python3
"""Android app: write plain startup markers to stderr so the launcher can follow CCCP in game.log.

The Android launcher watches the game log for the desktop port's markers; CCCP has none of its own,
so it looks stuck while starting, and crash messages are wrong. Idempotent.
Usage: android-game-log-markers.py <cccp checkout>
"""

import pathlib, sys

root = pathlib.Path(sys.argv[1])


def add_include(text, include, after):
    if include in text:
        return text
    assert text.count(after) == 1, (
        f"expected once: {after!r} (found {text.count(after)})"
    )
    return text.replace(after, after + include, 1)


def patch(path, replacements):
    text = path.read_text()
    changed = False
    for marker, old, new in replacements:
        if marker in text:
            continue
        assert text.count(old) == 1, (
            f"{path.name}: expected once: {old!r} (found {text.count(old)})"
        )
        text = text.replace(old, new, 1)
        changed = True
    if changed:
        path.write_text(text)


window = root / "Source/Managers/WindowMan.cpp"
t = window.read_text()
if "Pocket Foundry: OpenGL initialised" not in t:
    t = add_include(t, "#include <cstdio>\n", "#include <cstdlib>\n")
    old = "\tSetShapesTexture(shapesTexture, {0.0f, 0.0f, 1.0f, 1.0f});\n}"
    new = (
        "\tSetShapesTexture(shapesTexture, {0.0f, 0.0f, 1.0f, 1.0f});\n"
        '\tfprintf(stderr, "Pocket Foundry: OpenGL initialised\\n");\n'
        "\tfflush(stderr);\n}"
    )
    assert t.count(old) == 1, (
        f"WindowMan.cpp: expected once: {old!r} (found {t.count(old)})"
    )
    window.write_text(t.replace(old, new, 1))

main = root / "Source/Main.cpp"
t = main.read_text()
if "Pocket Foundry: loading data" not in t or "Pocket Foundry: game ready" not in t:
    t = add_include(t, "#include <cstdio>\n", '#include "allegro.h"\n')
    main.write_text(t)
patch(
    main,
    [
        (
            "Pocket Foundry: loading data",
            "\tg_PresetMan.LoadAllDataModules();\n",
            '\tfprintf(stderr, "Pocket Foundry: loading data\\n");\n'
            "\tfflush(stderr);\n\tg_PresetMan.LoadAllDataModules();\n",
        ),
        (
            "Pocket Foundry: game ready",
            "\t\tif (!g_ActivityMan.Initialize()) {\n",
            '\t\tfprintf(stderr, "Pocket Foundry: game ready\\n");\n'
            "\t\tfflush(stderr);\n\t\tif (!g_ActivityMan.Initialize()) {\n",
        ),
    ],
)
print("game log markers patched")
