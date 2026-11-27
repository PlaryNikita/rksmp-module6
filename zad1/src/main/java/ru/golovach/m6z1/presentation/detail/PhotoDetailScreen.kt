package ru.golovach.m6z1.presentation.detail

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import kotlinx.coroutines.launch
import ru.golovach.m6z1.di.AppModule
import ru.golovach.m6z1.domain.model.Photo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoDetailScreen(id: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val photo by produceState<Photo?>(null, id) { value = AppModule.getPhoto(id) }
    var downloading by remember { mutableStateOf(false) }

    // SAF: пользователь выбирает место сохранения (по умолчанию — Downloads)
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg")) { uri ->
        val p = photo ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            downloading = true
            val msg = try {
                ctx.contentResolver.openOutputStream(uri)!!.use { AppModule.downloadPhoto(p, it) }
                "Фото сохранено"
            } catch (e: Exception) { "Ошибка скачивания: ${e.message}" }
            downloading = false
            snackbar.showSnackbar(msg)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Фото #$id") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } })
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { pad ->
        val p = photo ?: return@Scaffold
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp)) {
            SubcomposeAsyncImage(
                model = p.downloadUrl, contentDescription = p.author, contentScale = ContentScale.FillWidth,
                loading = { Box(Modifier.fillMaxWidth().height(240.dp)) { CircularProgressIndicator(Modifier.padding(100.dp)) } },
                modifier = Modifier.fillMaxWidth()
            )
            Text(p.author, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
            Text("Размер: ${p.width} × ${p.height} px")
            Text("Ссылка: ${p.pageUrl}", style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = { saver.launch("picsum_${p.id}_${p.author.replace(' ', '_')}.jpg") },
                enabled = !downloading,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            ) { Text(if (downloading) "Скачивание…" else "Скачать фото") }
        }
    }
}
