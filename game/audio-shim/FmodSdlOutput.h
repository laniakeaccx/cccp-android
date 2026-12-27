#pragma once
#include "fmod/fmod.hpp"

namespace RTE {
	/// Registers an FMOD output plugin that plays through SDL's audio and makes it the system's output.
	/// Needed where FMOD finds neither PulseAudio nor ALSA (the Pocket Foundry runtime on Android).
	/// Call before System::init(). Returns FMOD_OK on success.
	FMOD_RESULT UseSdlAudioOutput(FMOD::System* system);
}
