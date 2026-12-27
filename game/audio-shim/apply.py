#!/usr/bin/env python3
"""Adds the SDL audio output for FMOD to a CCCP checkout. Idempotent. Opt-in at run time: CCCP_AUDIO_OUTPUT=sdl."""
import pathlib, shutil, sys

src = pathlib.Path(sys.argv[1])
here = pathlib.Path(__file__).parent
mgr = src / "Source" / "Managers"
MARK = "CCCP_AUDIO_OUTPUT"

shutil.copy(here / "FmodSdlOutput.h", mgr / "FmodSdlOutput.h")
shutil.copy(here / "FmodSdlOutput.cpp", mgr / "FmodSdlOutput.cpp")

mb = mgr / "meson.build"
t = mb.read_text()
if "FmodSdlOutput.cpp" not in t:
    assert "'AudioMan.cpp'," in t, "meson.build layout changed"
    mb.write_text(t.replace("'AudioMan.cpp',", "'AudioMan.cpp',\n'FmodSdlOutput.cpp',", 1))

am = mgr / "AudioMan.cpp"
t = am.read_text()
if MARK not in t:
    inc = '#include "AudioMan.h"\n'
    assert inc in t, "AudioMan.cpp include layout changed"
    t = t.replace(inc, inc + '#include "FmodSdlOutput.h"\n#include <cstdlib>\n', 1)
    anchor = "\tFMOD_INITFLAGS flags = FMOD_INIT_VOL0_BECOMES_VIRTUAL;\n"
    assert anchor in t, "AudioMan::Initialize layout changed"
    block = (
        "\tif (const char* audioOutput = std::getenv(\"CCCP_AUDIO_OUTPUT\"); audioOutput && std::strcmp(audioOutput, \"sdl\") == 0) {\n"
        "\t\t// Platforms with neither PulseAudio nor ALSA (Android glibc runtime): play through SDL.\n"
        "\t\taudioSystemSetupResult = (audioSystemSetupResult == FMOD_OK) ? UseSdlAudioOutput(m_AudioSystem) : audioSystemSetupResult;\n"
        "\t}\n"
    )
    am.write_text(t.replace(anchor, block + anchor, 1))
print("audio shim applied")
