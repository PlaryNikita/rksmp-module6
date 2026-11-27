package ru.golovach.m6z3.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import ru.golovach.m6z3.di.AppModule
import ru.golovach.m6z3.domain.model.User
import ru.golovach.m6z3.presentation.UiState
import ru.golovach.m6z3.presentation.toUserMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDetailScreen(id: Int, onBack: () -> Unit, onLoggedOut: () -> Unit) {
    val scope = rememberCoroutineScope()
    var reload by remember { mutableIntStateOf(0) }
    val state by produceState<UiState<User>>(UiState.Loading, id, reload) {
        value = UiState.Loading
        value = try { UiState.Success(AppModule.getUser(id)) } catch (e: Exception) { UiState.Error(e.toUserMessage()) }
    }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Профиль") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } })
    }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val s = state) {
                UiState.Loading, UiState.Idle -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is UiState.Error -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s.message, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { reload++ }) { Text("Повторить") }
                }
                is UiState.Success -> Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val u = s.data
                    AsyncImage(u.image, u.fullName, Modifier.size(160.dp).clip(CircleShape))
                    Text("Имя: ${u.firstName}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp))
                    Text("Фамилия: ${u.lastName}", style = MaterialTheme.typography.titleLarge)
                    Text("Email: ${u.email}", modifier = Modifier.padding(top = 8.dp))
                    Text("Username: @${u.username}")
                    u.phone?.let { Text("Телефон: $it") }
                    u.company?.let { Text("Работа: $it", style = MaterialTheme.typography.bodySmall) }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { scope.launch { AppModule.logout(); onLoggedOut() } },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Выйти", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
