#!/usr/bin/env bash
set -euo pipefail

# The current nightly compiler crashes while compiling Qwen2.5 for Android.
# Use MLC's official Android-09262024 release, which includes the precompiled
# Qwen2.5-1.5B model library.  We still bundle the public model weights here,
# so the resulting installed app never downloads or calls an AI service.
OFFICIAL_APK_URL="https://github.com/mlc-ai/binary-mlc-llm-libs/releases/download/Android-09262024/mlc-chat.apk"
MODEL_ID="Qwen2.5-1.5B-Instruct-q4f16_1-MLC"
MODEL_REPO="mlc-ai/${MODEL_ID}"
APK_FILE="${RUNNER_TEMP:-/tmp}/mlc-chat-official.apk"
# This is the exact mlc-llm revision used by the official Android-09262024
# release from which the native runtime is extracted below.
MLC_LLM_COMMIT="32087e8301775f62dcd198540b4862fbac6e79c0"
MLC_LLM_SOURCE_DIR="${RUNNER_TEMP:-/tmp}/mlc-llm-official"

rm -rf mlc4j/output app/src/main/assets/models
mkdir -p mlc4j/output/arm64-v8a mlc4j/src/main/assets app/src/main/assets/models

curl --fail --location --retry 3 "$OFFICIAL_APK_URL" --output "$APK_FILE"
unzip -p "$APK_FILE" lib/arm64-v8a/libtvm4j_runtime_packed.so > mlc4j/output/arm64-v8a/libtvm4j_runtime_packed.so
unzip -p "$APK_FILE" assets/mlc-app-config.json > mlc4j/src/main/assets/mlc-app-config.json

# The Java binding and native runtime must come from the identical MLC source
# revision.  Do not substitute a generic Apache TVM release here.
git clone --recursive https://github.com/mlc-ai/mlc-llm.git "$MLC_LLM_SOURCE_DIR"
git -C "$MLC_LLM_SOURCE_DIR" checkout "$MLC_LLM_COMMIT"
git -C "$MLC_LLM_SOURCE_DIR" submodule update --init --recursive
mkdir -p "${RUNNER_TEMP:-/tmp}/tvm4j-classes"
find "$MLC_LLM_SOURCE_DIR/3rdparty/tvm/jvm/core/src/main/java" -name '*.java' -print0 \
  | xargs -0 javac --release 8 -d "${RUNNER_TEMP:-/tmp}/tvm4j-classes"
jar cf mlc4j/output/tvm4j_core.jar -C "${RUNNER_TEMP:-/tmp}/tvm4j-classes" .

MODEL_DIR="app/src/main/assets/models/${MODEL_ID}"
python - <<PY
from huggingface_hub import snapshot_download
snapshot_download(repo_id="${MODEL_REPO}", local_dir="${MODEL_DIR}")
PY

test -s mlc4j/output/arm64-v8a/libtvm4j_runtime_packed.so
test -s mlc4j/output/tvm4j_core.jar
test -f "$MODEL_DIR/mlc-chat-config.json"
test -f "$MODEL_DIR/ndarray-cache.json"
echo "Prepared official Qwen2.5 Android runtime and bundled offline model assets."

