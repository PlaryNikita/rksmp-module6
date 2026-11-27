package ru.golovach.m6z1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ru.golovach.m6z1.presentation.detail.PhotoDetailScreen
import ru.golovach.m6z1.presentation.list.PhotoListScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    val nav = rememberNavController()
                    NavHost(nav, startDestination = "list") {
                        composable("list") { PhotoListScreen(onOpen = { nav.navigate("detail/${it.id}") }) }
                        composable("detail/{id}") { e ->
                            PhotoDetailScreen(e.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
