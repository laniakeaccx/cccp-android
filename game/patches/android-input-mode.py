#!/usr/bin/env python3
"""Lets the Android app say which input the phone has (env CCCP_INPUT=pad|mouse). Idempotent.

Out of the box player 1 plays on mouse + WASD and a connected gamepad goes to player 3 with the "Generic Dual Analog"
preset (aim only on the d-pad). The app's on-screen gamepad is drawn as an Xbox 360 pad, so with CCCP_INPUT=pad player 1
takes the gamepad with the Xbox 360 preset (left stick moves, right stick aims, RT fires, LT pie menu, Y jumps...).
With CCCP_INPUT=mouse a player 1 left on a gamepad goes back to mouse + WASD. A player 1 that is already on the right kind
of device keeps whatever the player set up. Usage: android-input-mode.py <cccp checkout>
"""
import pathlib, sys

p = pathlib.Path(sys.argv[1]) / "Source/Managers/UInputMan.cpp"
t = p.read_text()
MARK = "CCCP_INPUT"
if MARK in t:
    print("input mode already patched")
    sys.exit(0)

inc = "#include <array>\n"
assert t.count(inc) == 1, "UInputMan.cpp includes changed"
t = t.replace(inc, "#include <array>\n#include <cstdlib>\n#include <cstring>\n", 1)

head = "int UInputMan::Initialize() {\n"
assert t.count(head) == 1, "UInputMan::Initialize layout changed"
block = '''	// Android app (CCCP_INPUT): player 1 plays with what is on the phone's screen. Settings are read by now.
	if (const char* inputMode = std::getenv("CCCP_INPUT")) {
		InputScheme& playerOne = m_ControlScheme[Players::PlayerOne];
		const bool wantsPad = std::strcmp(inputMode, "pad") == 0;
		const InputDevice device = playerOne.GetDevice();
		const bool onPad = device >= InputDevice::DEVICE_GAMEPAD_1 && device <= InputDevice::DEVICE_GAMEPAD_4;
		if (wantsPad && !onPad) {
			// Gamepad 1 goes to player 1; whoever had it (player 3 by default) moves to a gamepad that isn't there.
			for (InputScheme& scheme: m_ControlScheme) {
				if (&scheme != &playerOne && scheme.GetDevice() == InputDevice::DEVICE_GAMEPAD_1) {
					scheme.SetDevice(InputDevice::DEVICE_GAMEPAD_3);
				}
			}
			playerOne.SetDevice(InputDevice::DEVICE_GAMEPAD_1);
			playerOne.SetPreset(InputScheme::InputPreset::PresetGamepadXbox360);
		} else if (!wantsPad && onPad) {
			playerOne.ResetToPlayerDefaults(Players::PlayerOne);
		}
	}

'''
t = t.replace(head, head + block, 1)
p.write_text(t)
print("input mode patched")
