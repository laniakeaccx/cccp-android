#!/usr/bin/env python3
"""Android app, pad mode (CCCP_INPUT=pad): a finger works in the buy, inventory and picker menus, and Fire is on the left trigger.

The game only listens to the mouse for a player on mouse + keyboard. Here a touch (which arrives as the left button)
makes a gamepad player "have a pointer" for as long as the finger is down, plus the frame it lifts.
Idempotent. Usage: android-touch-menus.py <cccp checkout>
"""
import pathlib, re, sys

root = pathlib.Path(sys.argv[1]) / "Source"
MARK = "IsTouchPointer"
# InventoryMenuGUI and ObjectPickerGUI have no GUIControlManager until their full views are created, so the
# per-frame EnableMouse call must not touch them before that. Wrapping it here also repairs old patched checkouts.
GUARDS = {
    "Menus/InventoryMenuGUI.cpp": ("m_MenuController", "m_GUIControlManager->EnableMouse(m_MenuController->HasPointer());"),
    "Menus/ObjectPickerGUI.cpp": ("m_Controller", "m_GUIControlManager->EnableMouse(m_Controller->HasPointer());"),
}

def guard():
    for name, (controller, call) in GUARDS.items():
        path = root / name
        t = path.read_text()
        head = f"::Update() {{\n\t{call}\n"
        if head in t:
            t = t.replace(head, f"::Update() {{\n\tif (m_GUIControlManager && {controller}) {{\n\t\t{call}\n\t}}\n", 1)
            path.write_text(t)
            print(f"guarded the pointer call in {name}")

if MARK in (root / "Managers/UInputMan.h").read_text():
    guard()
    print("touch menus already patched")
    sys.exit(0)
out = {}

def text(name):
    return out[name] if name in out else (root / name).read_text()

def sub(name, old, new):
    t = text(name)
    assert t.count(old) == 1, f"{name}: expected once: {old!r} (found {t.count(old)})"
    out[name] = t.replace(old, new, 1)

U = "Managers/UInputMan.cpp"
line = next(l for l in text("Managers/UInputMan.h").splitlines(True) if "bool MouseButtonReleased(int" in l)
sub("Managers/UInputMan.h", line, line + """
		/// Android: whether a finger on the screen is acting as this gamepad player's pointer right now.
		bool IsTouchPointer(int whichPlayer) const;
""")
sub(U, "bool UInputMan::GetMouseButtonState(", """bool UInputMan::IsTouchPointer(int whichPlayer) const {
	static const char* inputMode = std::getenv("CCCP_INPUT");
	if (!inputMode || std::strcmp(inputMode, "pad") != 0 || whichPlayer != Players::PlayerOne) {
		return false;
	}
	const auto mouse = m_MouseStates.find(0);
	return mouse != m_MouseStates.end() && (mouse->second.state[MouseButtons::MOUSE_LEFT] || mouse->second.change[MouseButtons::MOUSE_LEFT]);
}

bool UInputMan::GetMouseButtonState(""")
sub(U, "playerDevice != InputDevice::DEVICE_MOUSE_KEYB) {\n\t\treturn false;\n\t}\n\n\tstd::unordered_map<SDL_MouseID, Mouse>::const_iterator",
       "playerDevice != InputDevice::DEVICE_MOUSE_KEYB && !IsTouchPointer(whichPlayer)) {\n\t\treturn false;\n\t}\n\n\tstd::unordered_map<SDL_MouseID, Mouse>::const_iterator")

# Fire goes to the left trigger, so the right thumb can stay on the aim stick. Only the preset's own layout is swapped.
sub(U, "\t\t\tplayerOne.ResetToPlayerDefaults(Players::PlayerOne);\n\t\t}\n", """			playerOne.ResetToPlayerDefaults(Players::PlayerOne);
		}
		if (wantsPad) {
			auto& mappings = *playerOne.GetInputMappings();
			if (mappings[InputElements::INPUT_FIRE].GetPresetDescription() == "R. Trigger" &&
			    mappings[InputElements::INPUT_PIEMENU_ANALOG].GetPresetDescription() == "L. Trigger") {
				std::swap(mappings[InputElements::INPUT_FIRE], mappings[InputElements::INPUT_PIEMENU_ANALOG]);
			}
		}
""")

sub("System/Controller.h", "bool IsMouseControlled() const;", """bool IsMouseControlled() const;

		/// Whether there is a pointer to click with: a mouse, or (Android) a finger on the screen.
		bool HasPointer() const;""")
C = "System/Controller.cpp"
sub(C, "bool Controller::IsMouseControlled() const {", """bool Controller::HasPointer() const {
	return IsMouseControlled() || g_UInputMan.IsTouchPointer(m_Player);
}

bool Controller::IsMouseControlled() const {""")
last = "\t\tm_ControlStates[ControlState::RELEASE_SECONDARY] = g_UInputMan.MouseButtonReleased(activeSecondary, m_Player);\n\t}\n"
sub(C, last, last + """
	// A finger clicks too, on top of what the gamepad does.
	if (!IsMouseControlled() && g_UInputMan.IsTouchPointer(m_Player)) {
		m_ControlStates[ControlState::PRIMARY_ACTION] = m_ControlStates[ControlState::PRIMARY_ACTION] || g_UInputMan.MouseButtonHeld(MouseButtons::MOUSE_LEFT, m_Player);
		m_ControlStates[ControlState::PRESS_PRIMARY] = m_ControlStates[ControlState::PRESS_PRIMARY] || g_UInputMan.MouseButtonPressed(MouseButtons::MOUSE_LEFT, m_Player);
		m_ControlStates[ControlState::RELEASE_PRIMARY] = m_ControlStates[ControlState::RELEASE_PRIMARY] || g_UInputMan.MouseButtonReleased(MouseButtons::MOUSE_LEFT, m_Player);
	}
""")

for name in ["BuyMenuGUI", "InventoryMenuGUI", "ObjectPickerGUI", "AreaPickerGUI"]:
    f = f"Menus/{name}.cpp"
    out[f] = text(f).replace("IsMouseControlled()", "HasPointer()")
# Menus that only switched the mouse on when opened now follow the finger every frame.
for name, member in [("InventoryMenuGUI", "m_GUIControlManager->EnableMouse(m_MenuController"),
                     ("ObjectPickerGUI", "m_GUIControlManager->EnableMouse(m_Controller")]:
    f = f"Menus/{name}.cpp"
    head = re.search(rf"^void {name}::Update\(\) \{{\n", out[f], re.M)
    assert head, f"{f}: no Update()"
    out[f] = out[f][:head.end()] + f"\t{member}->HasPointer());\n" + out[f][head.end():]

# Nothing is written until every edit has found its place.
for name, t in out.items():
    (root / name).write_text(t)
guard()
print("touch menus patched")
