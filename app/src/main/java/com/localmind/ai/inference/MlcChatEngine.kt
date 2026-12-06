package com.localmind.ai.inference

import ai.mlc.mlcllm.MLCEngine
import ai.mlc.mlcllm.OpenAIProtocol
import ai.mlc.mlcllm.OpenAIProtocol.ChatCompletionMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MlcChatEngine {
  private val engine = MLCEngine()
  private var loaded = false
  suspend fun load(path: File, modelLib: String) = withContext(Dispatchers.IO) { engine.unload(); engine.reload(path.absolutePath, modelLib); loaded = true }
  suspend fun stream(messages: List<ChatCompletionMessage>, onToken: (String) -> Unit) = withContext(Dispatchers.IO) {
    check(loaded) { "모델이 준비되지 않았습니다." }
    for (response in engine.chat.completions.create(messages = messages, max_tokens = 512, temperature = 0.7f, stream_options = OpenAIProtocol.StreamOptions(include_usage = true))) {
      response.choices.forEach { choice -> choice.delta.content?.asText()?.let(onToken) }
    }
  }
  fun stop() { engine.abort() }
  fun unload() { if (loaded) { engine.unload(); loaded = false } }
}

