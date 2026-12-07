package com.localmind.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() { override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); enableEdgeToEdge(); setContent { LocalMindApp() } } }
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun LocalMindApp(vm: ChatViewModel = androidx.lifecycle.viewmodel.compose.viewModel()) { var dark by remember { mutableStateOf(true) }; val state by vm.state.collectAsStateWithLifecycle(); val conversations by vm.conversations.collectAsStateWithLifecycle()
  MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) { Scaffold(topBar = { TopAppBar(title = { Column { Text("LocalMind AI", fontWeight = FontWeight.Bold); Text("Qwen2.5 · 완전 오프라인", style = MaterialTheme.typography.labelSmall) } }, actions = { TextButton(onClick=vm::startModel, enabled=!state.loading) { Text("모델 시작") }; IconButton(onClick={dark=!dark}) { Icon(if(dark) Icons.Default.LightMode else Icons.Default.DarkMode, "테마") }; IconButton(onClick=vm::newConversation) { Icon(Icons.Default.Add, "새 대화") } }) }, bottomBar = { InputBar(state, vm) }) { pad ->
    Column(Modifier.padding(pad).fillMaxSize()) { if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth()); LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(state.messages, key={it.id}) { msg -> Surface(tonalElevation=if(msg.role=="user") 3.dp else 0.dp, shape=MaterialTheme.shapes.medium, modifier=Modifier.fillMaxWidth()) { Text(msg.text.ifEmpty { "생성 중…" }, Modifier.padding(14.dp)) } }; if (conversations.size > 1) item { Text("저장된 대화 ${conversations.size}개", style=MaterialTheme.typography.labelSmall) } }
    }
  }; state.error?.let { AlertDialog(onDismissRequest=vm::clearError, confirmButton={TextButton(onClick=vm::clearError){Text("확인")}}, title={Text("LocalMind AI")}, text={Text(it)}) } }
}
@Composable private fun InputBar(state: ChatUiState, vm: ChatViewModel) { Surface(tonalElevation=3.dp) { Row(Modifier.navigationBarsPadding().padding(10.dp), horizontalArrangement=Arrangement.spacedBy(8.dp)) { OutlinedTextField(value=state.input, onValueChange=vm::setInput, modifier=Modifier.weight(1f), placeholder={Text(if(state.loading) "모델을 준비하는 중…" else "한국어로 무엇이든 물어보세요")}, enabled=!state.generating && !state.loading, maxLines=4); if(state.generating) { IconButton(onClick=vm::stop) { Icon(Icons.Default.Stop,"생성 중지") }; IconButton(onClick=vm::regenerate) { Icon(Icons.Default.Refresh,"재생성") } } else IconButton(onClick=vm::send, enabled=state.input.isNotBlank()&&!state.loading) { Icon(Icons.Default.Send,"전송") } } } }

