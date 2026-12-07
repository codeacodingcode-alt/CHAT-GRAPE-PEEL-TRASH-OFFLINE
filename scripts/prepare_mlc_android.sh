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
TVM_VERSION="v0.17.0"
TVM_ARCHIVE="${RUNNER_TEMP:-/tmp}/tvm-${TVM_VERSION}.tar.gz"
TVM_SOURCE_DIR="${RUNNER_TEMP:-/tmp}/tvm-${TVM_VERSION#v}"

rm -rf mlc4j/output app/src/main/assets/models
mkdir -p mlc4j/output/arm64-v8a mlc4j/src/main/assets app/src/main/assets/models

curl --fail --location --retry 3 "$OFFICIAL_APK_URL" --output "$APK_FILE"
unzip -p "$APK_FILE" lib/arm64-v8a/libtvm4j_runtime_packed.so > mlc4j/output/arm64-v8a/libtvm4j_runtime_packed.so
unzip -p "$APK_FILE" assets/mlc-app-config.json > mlc4j/src/main/assets/mlc-app-config.json

# MLC's Android package contains the native runtime but not the small Java
# binding JAR.  Build that binding from Apache TVM's matching release so the
# mlc4j sources can link to org.apache.tvm.* at compile time.
curl --fail --location --retry 3 \
  "https://github.com/apache/tvm/archive/refs/tags/${TVM_VERSION}.tar.gz" \
  --output "$TVM_ARCHIVE"
tar -xzf "$TVM_ARCHIVE" -C "${RUNNER_TEMP:-/tmp}"
mkdir -p "${RUNNER_TEMP:-/tmp}/tvm4j-classes"
find "$TVM_SOURCE_DIR/jvm/core/src/main/java" -name '*.java' -print0 \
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

