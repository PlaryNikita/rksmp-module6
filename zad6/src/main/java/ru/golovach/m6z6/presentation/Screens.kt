package ru.golovach.m6z6.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import ru.golovach.m6z6.data.remote.BASE_URL
import ru.golovach.m6z6.data.remote.HttpError
import ru.golovach.m6z6.di.AppModule
import ru.golovach.m6z6.domain.model.Category
import ru.golovach.m6z6.domain.model.FavoritePrize
import ru.golovach.m6z6.domain.model.Laureate

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun Throwable.msg(): String = when (this) {
    is HttpError -> if (code == 401) "Неверные данные или токен истёк" else message ?: "HTTP $code"
    is java.net.ConnectException -> "Сервер $BASE_URL недоступен. Запущен ли сервер из задания 5?"
    is java.net.SocketTimeoutException -> "Сервер не отвечает"
    else -> message ?: "Ошибка"
}

// ---------------- Вход ----------------
class LoginViewModel : ViewModel() {
    val state = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    fun login(u: String, p: String) = viewModelScope.launch {
        state.value = UiState.Loading
        state.value = try { AppModule.login(u, p); UiState.Success(Unit) } catch (e: Exception) { UiState.Error(e.msg()) }
    }
}

@Composable
fun LoginScreen(onSuccess: () -> Unit, vm: LoginViewModel = viewModel()) {
    var u by remember { mutableStateOf("") }
    var p by remember { mutableStateOf("") }
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(s) { if (s is UiState.Success) onSuccess() }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Nobel Prize", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("Собственный сервер: $BASE_URL", color = MaterialTheme.colorScheme.outline)
        OutlinedTextField(u, { u = it }, label = { Text("Логин") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 24.dp))
        OutlinedTextField(p, { p = it }, label = { Text("Пароль") }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        (s as? UiState.Error)?.let { Text(it.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
        Button(onClick = { vm.login(u, p) }, enabled = s !is UiState.Loading && u.isNotBlank() && p.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            if (s is UiState.Loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Войти")
        }
        TextButton(onClick = { u = "golovach"; p = "mirea2026" }) { Text("Подставить тестового пользователя") }
    }
}

// ---------------- Список лауреатов ----------------
class LaureatesViewModel : ViewModel() {
    val state = MutableStateFlow<UiState<List<Laureate>>>(UiState.Loading)
    val year = MutableStateFlow<Int?>(null)
    val category = MutableStateFlow<Category?>(null)
    private var job: Job? = null
    init { load() }
    fun setYear(y: Int?) { year.value = y; load() }
    fun setCategory(c: Category?) { category.value = c; load() }
    fun load() {
        job?.cancel()
        job = viewModelScope.launch {
            state.value = UiState.Loading
            state.value = try { UiState.Success(AppModule.getLaureates(year.value, category.value?.code)) } catch (e: Exception) { UiState.Error(e.msg()) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaureatesScreen(onOpen: (Laureate) -> Unit, onFavorites: () -> Unit, onLogout: () -> Unit, vm: LaureatesViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val year by vm.year.collectAsStateWithLifecycle()
    val cat by vm.category.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    Scaffold(topBar = {
        TopAppBar(title = { Text("Лауреаты (свой API)") }, actions = {
            IconButton(onClick = onFavorites) { Icon(Icons.Default.Favorite, "Избранное", tint = Color(0xFFE53935)) }
            IconButton(onClick = { scope.launch { AppModule.logout(); onLogout() } }) { Icon(Icons.AutoMirrored.Filled.ExitToApp, "Выйти") }
        })
    }) { pad ->
        Column(Modifier.padding(pad)) {
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Dropdown("Год: ${year ?: "все"}", listOf<Int?>(null) + (2024 downTo 2015), { it?.toString() ?: "Все годы" }, vm::setYear, Modifier.weight(1f))
                Dropdown("Категория: ${cat?.code ?: "все"}", listOf<Category?>(null) + Category.entries, { it?.code ?: "Все категории" }, vm::setCategory, Modifier.weight(1.3f))
            }
            Box(Modifier.fillMaxSize()) {
                when (val st = s) {
                    UiState.Loading, UiState.Idle -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    is UiState.Error -> ErrorBox(st.message, Modifier.align(Alignment.Center), vm::load)
                    is UiState.Success -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { Text("Найдено: ${st.data.size}", style = MaterialTheme.typography.labelLarge) }
                        items(st.data, key = { it.id }) { l ->
                            Card(Modifier.fillMaxWidth().clickable { onOpen(l) }) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("${l.year} • ${l.category}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(l.fullName, fontWeight = FontWeight.Bold)
                                    Text(l.shortMotivation, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- Детали ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(id: Int, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var reload by remember { mutableIntStateOf(0) }
    var favorite by remember { mutableStateOf(false) }
    val s by produceState<UiState<Laureate>>(UiState.Loading, id, reload) {
        value = UiState.Loading
        value = try {
            val l = AppModule.getLaureate(id)
            favorite = runCatching { AppModule.favorites.list().any { it.prizeId == l.prizeId } }.getOrDefault(false)
            UiState.Success(l)
        } catch (e: Exception) { UiState.Error(e.msg()) }
    }
    Scaffold(
        topBar = { TopAppBar(title = { Text("Лауреат") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val st = s) {
                UiState.Loading, UiState.Idle -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is UiState.Error -> ErrorBox(st.message, Modifier.align(Alignment.Center)) { reload++ }
                is UiState.Success -> {
                    val l = st.data
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(120.dp).clip(CircleShape).background(Color(0xFF90A4AE)), contentAlignment = Alignment.Center) {
                            Text(l.fullName.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString(""), fontSize = 40.sp, color = Color.White)
                        }
                        Text(l.fullName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
                        Text("${l.year} • ${l.category}${l.portion?.let { " • доля $it" } ?: ""}", color = MaterialTheme.colorScheme.primary)
                        Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Страна: ${l.country ?: "нет данных"}")
                            Text("Формулировка (motivation):", fontWeight = FontWeight.Bold)
                            Text(l.motivation)
                        }
                        OutlinedButton(onClick = {
                            scope.launch {
                                val msg = try {
                                    AppModule.favorites.set(l.prizeId, !favorite); favorite = !favorite
                                    if (favorite) "Премия добавлена в избранное" else "Премия удалена из избранного"
                                } catch (e: Exception) { e.msg() }
                                snackbar.showSnackbar(msg)
                            }
                        }, modifier = Modifier.padding(top = 20.dp)) {
                            Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = Color(0xFFE53935))
                            Text(if (favorite) "  В избранном" else "  Добавить премию в избранное")
                        }
                    }
                }
            }
        }
    }
}

// ---------------- Избранное ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(onBack: () -> Unit) {
    var reload by remember { mutableIntStateOf(0) }
    val s by produceState<UiState<Pair<String, List<FavoritePrize>>>>(UiState.Loading, reload) {
        value = try { UiState.Success(AppModule.repo.username() to AppModule.favorites.list()) } catch (e: Exception) { UiState.Error(e.msg()) }
    }
    Scaffold(topBar = { TopAppBar(title = { Text("Избранные премии") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } }) }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val st = s) {
                UiState.Loading, UiState.Idle -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is UiState.Error -> ErrorBox(st.message, Modifier.align(Alignment.Center)) { reload++ }
                is UiState.Success -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Text("Пользователь: ${st.data.first}", fontWeight = FontWeight.Bold) }
                    if (st.data.second.isEmpty()) item { Text("Избранное пусто") }
                    items(st.data.second, key = { it.prizeId }) { f ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text("${f.year} • ${f.category}", color = MaterialTheme.colorScheme.primary)
                                Text(f.title, fontWeight = FontWeight.Bold)
                                Text("Добавлено: ${f.addedAt}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorBox(message: String, modifier: Modifier = Modifier, onRetry: () -> Unit) {
    Column(modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        Button(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) { Text("Повторить") }
    }
}

@Composable
fun <T> Dropdown(label: String, items: List<T>, title: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 8.dp)) {
            Text(label, maxLines = 1, modifier = Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.heightIn(max = 360.dp)) {
            items.forEach { item -> DropdownMenuItem(text = { Text(title(item)) }, onClick = { open = false; onSelect(item) }) }
        }
    }
}
