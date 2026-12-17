#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
if [ ! -d whisper.cpp ]; then
  git clone --depth 1 --branch v1.7.6 https://github.com/ggml-org/whisper.cpp.git whisper.cpp
fi
test "$(git -C whisper.cpp rev-parse HEAD)" = a8d002cfd879315632a579e73f0148d06959de36
mkdir -p app/src/main/assets
model=app/src/main/assets/tiny.bin
if [ ! -f "$model" ]; then
  curl -fsSL --retry 2 https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-tiny.en-q5_1.bin -o "$model.part"
  echo "c77c5766f1cef09b6b7d47f21b546cbddd4157886b3b5d6d4f709e91e66c7c2b  $model.part" | sha256sum -c -
  mv "$model.part" "$model"
fi
echo "c77c5766f1cef09b6b7d47f21b546cbddd4157886b3b5d6d4f709e91e66c7c2b  $model" | sha256sum -c -
cp whisper.cpp/LICENSE app/src/main/assets/whisper.LICENSE
