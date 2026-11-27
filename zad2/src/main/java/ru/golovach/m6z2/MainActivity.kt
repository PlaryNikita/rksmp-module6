package ru.golovach.m6z2

import android.net.Uri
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
import ru.golovach.m6z2.presentation.detail.LaureateDetailScreen
import ru.golovach.m6z2.presentation.list.LaureatesScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    val nav = rememberNavController()
                    NavHost(nav, startDestination = "list") {
                        composable("list") {
                            LaureatesScreen(onOpen = { nav.navigate("detail/${it.id}/${it.year}/${Uri.encode(it.category)}") })
                        }
                        composable("detail/{id}/{year}/{category}") { e ->
                            val a = e.arguments
                            LaureateDetailScreen(a?.getString("id") ?: "", a?.getString("year") ?: "", a?.getString("category") ?: "",
                                onBack = { nav.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
