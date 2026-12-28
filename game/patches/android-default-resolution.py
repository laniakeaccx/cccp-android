#!/usr/bin/env python3
"""Android app: on the first start (no Settings.ini yet) scale to the window with a 2x interface.

Same result as Video -> 2x -> Scale To Window. A saved Settings.ini is left alone. Idempotent.
Usage: android-default-resolution.py <cccp checkout>
"""
import pathlib, sys

p = pathlib.Path(sys.argv[1]) / "Source/Managers/WindowMan.cpp"
t = p.read_text()
if "Android default resolution" in t:
    print("default resolution already patched")
    sys.exit(0)

old = "\tValidateResolution(m_ResX, m_ResY, m_ResMultiplier);\n\n\tSDL_GL_SetAttribute"
assert t.count(old) == 1, f"WindowMan.cpp: expected once: {old!r} (found {t.count(old)})"
new = """\t// Android default resolution: a new install fills the screen at 2x, or at 1x if 2x would be below the minimum.
\tif (std::getenv("CCCP_INPUT") && g_SettingsMan.SettingsNeedOverwrite()) {
\t\tconst bool fits2x = m_PrimaryWindowDisplayWidth / 2 >= c_MinResX && m_PrimaryWindowDisplayHeight / 2 >= c_MinResY;
\t\tm_ResMultiplier = fits2x ? 2.0f : 1.0f;
\t\tm_ResX = m_PrimaryWindowDisplayWidth / static_cast<int>(m_ResMultiplier);
\t\tm_ResY = m_PrimaryWindowDisplayHeight / static_cast<int>(m_ResMultiplier);
\t}

"""
t = t.replace(old, new + old, 1)
if "#include <cstdlib>" not in t:
    t = t.replace('#include "WindowMan.h"\n', '#include "WindowMan.h"\n#include <cstdlib>\n', 1)
p.write_text(t)
print("default resolution patched")
