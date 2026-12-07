package com.localmind.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ai.mlc.mlcllm.OpenAIProtocol.ChatCompletionMessage
import ai.mlc.mlcllm.OpenAIProtocol.ChatCompletionRole
import com.localmind.ai.data.*
import com.localmind.ai.inference.MlcChatEngine
import com.localmind.ai.inference.ModelInstaller
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class UiMessage(val id: Long, val role: String, val text: String)
data class ChatUiState(val conversationId: Long? = null, val messages: List<UiMessage> = emptyList(), val input: String = "", val generating: Boolean = false, val loading: Boolean = true, val error: String? = null)

class ChatViewModel(app: Application) : AndroidViewModel(app) {
  private val dao = ChatDatabase.create(app).dao(); private val engine = MlcChatEngine()
  private val selected = MutableStateFlow<Long?>(null); private val draft = MutableStateFlow(""); private val working = MutableStateFlow(false); private val liveText = MutableStateFlow(""); private val loading = MutableStateFlow(true); private val error = MutableStateFlow<String?>(null)
  val conversations = dao.conversations().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
  private val stored = selected.flatMapLatest { id -> if (id == null) flowOf(emptyList()) else dao.messages(id) }
  private val coreState = combine(selected, stored, draft, working, liveText) { id, msgs, input, busy, live ->
    ChatUiState(id, msgs.map { UiMessage(it.id, it.role, it.text) } + if (busy) listOf(UiMessage(-1, "assistant", live)) else emptyList(), input, busy)
  }
  val state = combine(coreState, loading, error) { core, load, err -> core.copy(loading = load, error = err) }.stateIn(viewModelScope, SharingStarted.Eagerly, ChatUiState())
  init { viewModelScope.launch { createConversation(); loading.value = false } }
  fun setInput(value: String) { draft.value = value }
  fun select(id: Long) { selected.value = id }
  fun newConversation() = viewModelScope.launch { createConversation() }
  private suspend fun createConversation() { selected.value = dao.insert(Conversation(title = "새 대화")) }
  fun startModel() { if (loading.value) return; viewModelScope.launch { prepareModel() } }
  private suspend fun prepareModel() = try { loading.value = true; withContext(Dispatchers.IO) {
    val installed = ModelInstaller.install(getApplication())
    engine.load(installed.folder, installed.modelLib)
  }; loading.value = false } catch (t: Throwable) { loading.value = false; error.value = "모델 초기화 실패: ${t.message}" }
  fun send() { val text = draft.value.trim(); val id = selected.value ?: return; if (text.isEmpty() || working.value || loading.value) return
    viewModelScope.launch { draft.value = ""; dao.insert(StoredMessage(conversationId=id, role="user", text=text)); dao.touch(id); generate(id) }
  }
  private suspend fun generate(id: Long) { working.value = true; liveText.value = ""
    val history = dao.messages(id).first().map { ChatCompletionMessage(role=if (it.role == "user") ChatCompletionRole.user else ChatCompletionRole.assistant, content=it.text) }
    try { engine.stream(history) { token -> liveText.value += token }
      if (liveText.value.isNotBlank()) dao.insert(StoredMessage(conversationId=id, role="assistant", text=liveText.value)); dao.touch(id)
    } catch (t: Throwable) { error.value = "생성 오류: ${t.message}" } finally { liveText.value = ""; working.value = false }
  }
  fun stop() { engine.stop() }
  fun regenerate() { val id = selected.value ?: return; if (working.value) return; viewModelScope.launch { dao.deleteLastAssistant(id); generate(id) } }
  fun clearError() { error.value = null }
  override fun onCleared() { engine.unload(); super.onCleared() }
}

