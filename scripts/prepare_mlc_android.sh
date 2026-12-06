#!/usr/bin/env bash
set -euo pipefail
# Run from repository root. Produces the official mlc4j runtime and APK assets.
: "${MLC_LLM_SOURCE_DIR:?Set this to a cloned mlc-ai/mlc-llm checkout}"
rm -rf build dist mlc4j/output app/src/main/assets/models
cp mlc-package-config.json "$MLC_LLM_SOURCE_DIR/android/MLCChat/mlc-package-config.json"
# Keep LocalMind's small abort() addition when MLC packaging copies the binding source.
cp mlc4j/src/main/java/ai/mlc/mlcllm/MLCEngine.kt "$MLC_LLM_SOURCE_DIR/android/mlc4j/src/main/java/ai/mlc/mlcllm/MLCEngine.kt"
cp mlc4j/src/main/java/ai/mlc/mlcllm/JSONFFIEngine.java "$MLC_LLM_SOURCE_DIR/android/mlc4j/src/main/java/ai/mlc/mlcllm/JSONFFIEngine.java"
pushd "$MLC_LLM_SOURCE_DIR/android/MLCChat"
python -m mlc_llm package
popd
cp -R "$MLC_LLM_SOURCE_DIR/android/MLCChat/dist/lib/mlc4j/output" mlc4j/
mkdir -p mlc4j/src/main/assets
cp "$MLC_LLM_SOURCE_DIR/android/MLCChat/dist/lib/mlc4j/src/main/assets/mlc-app-config.json" mlc4j/src/main/assets/
mkdir -p app/src/main/assets/models
cp -R "$MLC_LLM_SOURCE_DIR/android/MLCChat/dist/bundle/Qwen2.5-1.5B-Instruct-q4f16_1-MLC" app/src/main/assets/models/
echo "Prepared native runtime and bundled Qwen model assets."

