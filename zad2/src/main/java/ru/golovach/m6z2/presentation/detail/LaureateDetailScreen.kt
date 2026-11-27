package ru.golovach.m6z2.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ru.golovach.m6z2.di.AppModule
import ru.golovach.m6z2.domain.model.LaureateDetails
import ru.golovach.m6z2.presentation.UiState
import ru.golovach.m6z2.presentation.toUserMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaureateDetailScreen(id: String, year: String, category: String, onBack: () -> Unit) {
    var reload by remember { mutableIntStateOf(0) }
    val state by produceState<UiState<LaureateDetails>>(UiState.Loading, id, reload) {
        value = UiState.Loading
        value = try { UiState.Success(AppModule.getDetails(id, year, category)) } catch (e: Exception) { UiState.Error(e.toUserMessage()) }
    }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Лауреат") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } })
    }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val s = state) {
                UiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is UiState.Error -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s.message, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { reload++ }) { Text("Повторить") }
                }
                is UiState.Success -> {
                    val d = s.data; val l = d.laureate
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (d.portraitUrl != null)
                            AsyncImage(d.portraitUrl, l.fullName, Modifier.size(140.dp).clip(CircleShape))
                        else Box(Modifier.size(120.dp).clip(CircleShape).background(Color(0xFFB0BEC5)), contentAlignment = Alignment.Center) {
                            Text(l.fullName.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString(""), fontSize = 40.sp, color = Color.White)
                        }
                        Text(l.fullName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
                        Text("${l.year} • ${l.category}${l.portion?.let { " • доля премии $it" } ?: ""}", color = MaterialTheme.colorScheme.primary)
                        Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Страна: ${d.country}")
                            d.birthDate?.let { Text("Дата рождения / основания: $it") }
                            Text("Формулировка (motivation):", fontWeight = FontWeight.Bold)
                            Text(l.motivation.ifBlank { "—" })
                            d.wikipedia?.let { Text("Wikipedia: $it", style = MaterialTheme.typography.bodySmall) }
                            if (d.portraitUrl == null) Text("Фото в ответе API отсутствует", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
    }
}
