package ru.golovach.m6z2.presentation.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.golovach.m6z2.domain.model.Category
import ru.golovach.m6z2.domain.model.Laureate
import ru.golovach.m6z2.presentation.UiState
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaureatesScreen(onOpen: (Laureate) -> Unit, vm: LaureatesViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val year by vm.year.collectAsStateWithLifecycle()
    val category by vm.category.collectAsStateWithLifecycle()
    val years = remember { (Calendar.getInstance().get(Calendar.YEAR) - 1 downTo 1901).toList() }

    Scaffold(topBar = { TopAppBar(title = { Text("Нобелевские лауреаты") }) }) { pad ->
        Column(Modifier.padding(pad)) {
            // фильтры: год и категория
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Dropdown("Год: ${year ?: "все"}", listOf<Int?>(null) + years, { it?.toString() ?: "Все годы" }, vm::setYear, Modifier.weight(1f))
                Dropdown("Категория: ${category?.title ?: "все"}", listOf<Category?>(null) + Category.entries,
                    { it?.title ?: "Все категории" }, vm::setCategory, Modifier.weight(1.3f))
            }
            Box(Modifier.fillMaxSize()) {
                when (val s = state) {
                    UiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    is UiState.Error -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        Button(onClick = vm::load, modifier = Modifier.padding(top = 12.dp)) { Text("Повторить") }
                    }
                    is UiState.Success ->
                        if (s.data.isEmpty()) Text("Ничего не найдено", Modifier.align(Alignment.Center))
                        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(s.data, key = { "${it.id}_${it.year}_${it.category}" }) { l ->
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
