#include "FmodSdlOutput.h"
#include "fmod/fmod_output.h"
#include <SDL3/SDL.h>
#include <cstdint>
#include <vector>

namespace RTE {
	namespace {
		struct SdlOutput {
			SDL_AudioStream* stream = nullptr;
			FMOD_OUTPUT_STATE* state = nullptr;
			std::vector<int16_t> scratch;
		};

		constexpr int c_Channels = 2;

		void SDLCALL Feed(void* userdata, SDL_AudioStream* stream, int additional, int /*total*/) {
			auto* out = static_cast<SdlOutput*>(userdata);
			if (additional <= 0) {
				return;
			}
			const unsigned frames = static_cast<unsigned>(additional) / (sizeof(int16_t) * c_Channels);
			if (frames == 0) {
				return;
			}
			out->scratch.resize(static_cast<size_t>(frames) * c_Channels);
			// Mixes `frames` sample frames of the format chosen in Init() into the buffer.
			if (FMOD_OUTPUT_READFROMMIXER(out->state, out->scratch.data(), frames) == FMOD_OK) {
				SDL_PutAudioStreamData(stream, out->scratch.data(), static_cast<int>(frames * sizeof(int16_t) * c_Channels));
			}
		}

		FMOD_RESULT F_CALL GetNumDrivers(FMOD_OUTPUT_STATE*, int* numdrivers) {
			*numdrivers = 1;
			return FMOD_OK;
		}

		FMOD_RESULT F_CALL GetDriverInfo(FMOD_OUTPUT_STATE*, int id, char* name, int namelen, FMOD_GUID*, int* systemrate, FMOD_SPEAKERMODE* speakermode, int* speakermodechannels) {
			if (id != 0) {
				return FMOD_ERR_INVALID_PARAM;
			}
			SDL_strlcpy(name, "SDL default output", static_cast<size_t>(namelen));
			*systemrate = 48000;
			*speakermode = FMOD_SPEAKERMODE_STEREO;
			*speakermodechannels = c_Channels;
			return FMOD_OK;
		}

		FMOD_RESULT F_CALL Init(FMOD_OUTPUT_STATE* state, int, FMOD_INITFLAGS, int* outputrate, FMOD_SPEAKERMODE* speakermode, int* speakermodechannels, FMOD_SOUND_FORMAT* outputformat, int, int*, int*, void*) {
			if (!SDL_InitSubSystem(SDL_INIT_AUDIO)) {
				return FMOD_ERR_OUTPUT_INIT;
			}
			*speakermode = FMOD_SPEAKERMODE_STEREO;
			*speakermodechannels = c_Channels;
			*outputformat = FMOD_SOUND_FORMAT_PCM16;
			if (*outputrate <= 0) {
				*outputrate = 48000;
			}

			auto* out = new SdlOutput();
			out->state = state;
			SDL_AudioSpec spec;
			SDL_zero(spec);
			spec.format = SDL_AUDIO_S16;
			spec.channels = c_Channels;
			spec.freq = *outputrate;
			out->stream = SDL_OpenAudioDeviceStream(SDL_AUDIO_DEVICE_DEFAULT_PLAYBACK, &spec, Feed, out);
			if (!out->stream) {
				delete out;
				SDL_QuitSubSystem(SDL_INIT_AUDIO);
				return FMOD_ERR_OUTPUT_INIT;
			}
			state->plugindata = out;
			return FMOD_OK;
		}

		FMOD_RESULT F_CALL Start(FMOD_OUTPUT_STATE* state) {
			auto* out = static_cast<SdlOutput*>(state->plugindata);
			return SDL_ResumeAudioStreamDevice(out->stream) ? FMOD_OK : FMOD_ERR_OUTPUT_INIT;
		}

		FMOD_RESULT F_CALL Stop(FMOD_OUTPUT_STATE* state) {
			auto* out = static_cast<SdlOutput*>(state->plugindata);
			SDL_PauseAudioStreamDevice(out->stream);
			return FMOD_OK;
		}

		FMOD_RESULT F_CALL Close(FMOD_OUTPUT_STATE* state) {
			auto* out = static_cast<SdlOutput*>(state->plugindata);
			if (out) {
				SDL_DestroyAudioStream(out->stream);
				delete out;
				state->plugindata = nullptr;
			}
			SDL_QuitSubSystem(SDL_INIT_AUDIO);
			return FMOD_OK;
		}
	} // namespace

	FMOD_RESULT UseSdlAudioOutput(FMOD::System* system) {
		static FMOD_OUTPUT_DESCRIPTION description = {};
		description.apiversion = FMOD_OUTPUT_PLUGIN_VERSION;
		description.name = "CCCP SDL output";
		description.version = 1;
		description.method = FMOD_OUTPUT_METHOD_MIX_DIRECT; // SDL's audio thread drives the mixer
		description.getnumdrivers = GetNumDrivers;
		description.getdriverinfo = GetDriverInfo;
		description.init = Init;
		description.start = Start;
		description.stop = Stop;
		description.close = Close;

		unsigned int handle = 0;
		FMOD_RESULT result = system->registerOutput(&description, &handle);
		return result == FMOD_OK ? system->setOutputByPlugin(handle) : result;
	}
}
