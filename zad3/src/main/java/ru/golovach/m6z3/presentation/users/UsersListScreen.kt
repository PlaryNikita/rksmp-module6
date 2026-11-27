package ru.golovach.m6z3.presentation.users

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import ru.golovach.m6z3.di.AppModule
import ru.golovach.m6z3.domain.model.User
import ru.golovach.m6z3.presentation.UiState
import ru.golovach.m6z3.presentation.toUserMessage

class UsersViewModel : ViewModel() {
    val state = MutableStateFlow<UiState<List<User>>>(UiState.Loading)
    init { load() }
    fun load() = viewModelScope.launch {
        state.value = UiState.Loading
        state.value = try { UiState.Success(AppModule.getUsers()) } catch (e: Exception) { UiState.Error(e.toUserMessage()) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersListScreen(onOpen: (User) -> Unit, vm: UsersViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { TopAppBar(title = { Text("Пользователи") }) }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val s = state) {
                UiState.Loading, UiState.Idle -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is UiState.Error -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    Button(onClick = { vm.load() }, modifier = Modifier.padding(top = 12.dp)) { Text("Повторить") }
                }
                is UiState.Success -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(s.data, key = { it.id }) { u ->
                        Card(Modifier.fillMaxWidth().clickable { onOpen(u) }) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(u.image, u.fullName, Modifier.size(52.dp).clip(CircleShape))
                                Column(Modifier.padding(start = 12.dp)) {
                                    Text(u.fullName, fontWeight = FontWeight.Bold)
                                    Text("@${u.username}", style = MaterialTheme.typography.bodySmall)
                                    Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
