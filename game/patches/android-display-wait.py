#!/usr/bin/env python3
"""Android app: the game can start before the phone's screen has given the X server its size (1280x1024 until then).

It then found its resolution "too high" and waited behind a message box nobody could see. Wait for the real size, and
never put that box up on a phone. Idempotent. Usage: android-display-wait.py <cccp checkout>
"""
import pathlib, sys

p = pathlib.Path(sys.argv[1]) / "Source/Managers/WindowMan.cpp"
t = p.read_text()
if "CCCP_INPUT" in t:
    print("display wait already patched")
    sys.exit(0)

def sub(old, new):
    global t
    assert t.count(old) == 1, f"WindowMan.cpp: expected once: {old!r} (found {t.count(old)})"
    t = t.replace(old, new, 1)

sub("\tSDL_Rect currentDisplayBounds{};\n\tSDL_GetDisplayBounds(m_PrimaryWindowDisplayIndex, &currentDisplayBounds);\n\n\tm_PrimaryWindowDisplayWidth = currentDisplayBounds.w;\n\tm_PrimaryWindowDisplayHeight = currentDisplayBounds.h;\n\n\tMapDisplays(false);\n",
    """	SDL_Rect currentDisplayBounds{};
	SDL_GetDisplayBounds(m_PrimaryWindowDisplayIndex, &currentDisplayBounds);
	// Android app: up to 5 s for the screen to replace the X server's starting size.
	for (int tries = 0; std::getenv("CCCP_INPUT") && currentDisplayBounds.w == 1280 && currentDisplayBounds.h == 1024 && tries < 100; ++tries) {
		SDL_Delay(50);
		SDL_PumpEvents();
		SDL_GetDisplayBounds(m_PrimaryWindowDisplayIndex, &currentDisplayBounds);
	}

	m_PrimaryWindowDisplayWidth = currentDisplayBounds.w;
	m_PrimaryWindowDisplayHeight = currentDisplayBounds.h;

	MapDisplays(false);
""")
sub('\t\tresMultiplier = 1.0f;\n\t\tRTEError::ShowMessageBox("Resolution multiplier too high, overriding to fit!");\n\t\tg_SettingsMan.SetSettingsNeedOverwrite();\n',
    """		resMultiplier = 1.0f;
		// On a phone the box can't be seen or answered reliably, and the override isn't worth saving.
		if (!std::getenv("CCCP_INPUT")) {
			RTEError::ShowMessageBox("Resolution multiplier too high, overriding to fit!");
			g_SettingsMan.SetSettingsNeedOverwrite();
		}
""")
sub('#include "WindowMan.h"\n', '#include "WindowMan.h"\n#include <cstdlib>\n')
p.write_text(t)
print("display wait patched")
