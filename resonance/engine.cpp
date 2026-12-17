#include <jni.h>
#include <whisper.h>
#include <vector>
#include <string>
#include <memory>

// A single job owns its context. Release it before returning to the 3D scene.
extern "C" JNIEXPORT jbyteArray JNICALL
Java_net_kohsi_app_Resonance_decode(JNIEnv *env, jclass, jstring file, jshortArray pcm) {
    auto params = whisper_context_default_params();
    params.use_gpu = false;
    auto path = env->GetStringUTFChars(file, nullptr);
    std::unique_ptr<whisper_context, decltype(&whisper_free)> ctx(
        whisper_init_from_file_with_params(path, params), whisper_free);
    env->ReleaseStringUTFChars(file, path);
    if (!ctx) return nullptr;
    int length = env->GetArrayLength(pcm);
    std::vector<float> audio(length);
    auto samples = env->GetShortArrayElements(pcm, nullptr);
    for (int i=0; i<length; ++i) audio[i] = samples[i] / 32768.f;
    env->ReleaseShortArrayElements(pcm, samples, JNI_ABORT);
    auto p = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    p.n_threads = 2;
    p.language = "en";
    p.no_context = true;
    p.greedy.best_of = 1;
    p.temperature_inc = 0;
    p.print_progress = p.print_realtime = p.print_timestamps = false;
    if (whisper_full(ctx.get(), p, audio.data(), length)) return nullptr;
    std::string result;
    for(int i=0; i<whisper_full_n_segments(ctx.get()); ++i) {
        result += std::to_string(whisper_full_get_segment_t0(ctx.get(), i) * 10);
        result += "\t";
        result += whisper_full_get_segment_text(ctx.get(), i);
        result += "\n";
    }
    auto bytes = env->NewByteArray(result.size());
    env->SetByteArrayRegion(bytes, 0, result.size(), reinterpret_cast<const jbyte*>(result.data()));
    return bytes;
}
