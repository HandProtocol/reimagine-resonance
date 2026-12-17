# Reimagine Resonance

HandProtocol's Pixel 3a pilot for offline English transcription. The upstream Omi mobile app is retained. From Omi local recordings use Share as audio and select Reimagine Resonance in the Android share sheet. The receiving app asks for confirmation and decodes a copy. Originals stay with Omi.

The Android source in this directory implements the audio decoder and Whisper JNI interface for the companion. The Kohsi app packages the companion activity and supplies its own private wheel and Village assets. No upstream Omi account or backend is required by the decoder.

## Reproduce the engine build

Run `bash prepare.sh` here. It verifies whisper.cpp v1.7.6 and the tiny.en Q5_1 model. Use Android NDK 27.1 and CMake 3.22 or later.

```sh
cmake -S . -B build -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-23 -DCMAKE_BUILD_TYPE=Release
cmake --build build --target resonance -j2
```

AudioJob.run takes a private input file and emits a minute or less per callback, mono signed 16-bit PCM at 16 kHz, plus the start offset in seconds. Call Resonance.decode on a worker thread with an absolute model filename and PCM samples. Each UTF-8 output line contains milliseconds within the chunk, a tab and a transcript passage. Add the chunk offset once. A null result indicates model or inference failure.

For the Pixel test, run the 11-second sample in airplane mode. Record elapsed time, model version, phone model, peak memory, and any thermal warnings. Compare output to the original speech and repeat after a longer clip. Keep personal recordings out of test reports.
