package ru.golovach.m6z3.presentation.login

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import ru.golovach.m6z3.di.AppModule
import ru.golovach.m6z3.domain.model.User
import ru.golovach.m6z3.presentation.UiState
import ru.golovach.m6z3.presentation.toUserMessage

class LoginViewModel : ViewModel() {
    val state = MutableStateFlow<UiState<User>>(UiState.Idle)
    fun login(u: String, p: String) = viewModelScope.launch {
        state.value = UiState.Loading
        state.value = try { UiState.Success(AppModule.login(u, p)) } catch (e: Exception) { UiState.Error(e.toUserMessage()) }
    }
}

@Composable
fun LoginScreen(onSuccess: () -> Unit, vm: LoginViewModel = viewModel()) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(state) { if (state is UiState.Success) onSuccess() }

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Вход", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("dummyjson.com", color = MaterialTheme.colorScheme.outline)
        OutlinedTextField(username, { username = it }, label = { Text("Username") }, singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp))
        OutlinedTextField(password, { password = it }, label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        (state as? UiState.Error)?.let {
            Text(it.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
        }
        Button(
            onClick = { vm.login(username, password) },
            enabled = state !is UiState.Loading && username.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
        ) {
            if (state is UiState.Loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text("Войти")
        }
        TextButton(onClick = { username = "emilys"; password = "emilyspass" }, modifier = Modifier.padding(top = 8.dp)) {
            Text("Подставить тестовые данные (emilys / emilyspass)")
        }
    }
}
