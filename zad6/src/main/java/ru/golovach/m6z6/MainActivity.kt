package ru.golovach.m6z6

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ru.golovach.m6z6.di.AppModule
import ru.golovach.m6z6.presentation.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppModule.init(this)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    val loggedIn by produceState<Boolean?>(null) { value = AppModule.repo.isLoggedIn() }
                    if (loggedIn == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    else {
                        val nav = rememberNavController()
                        NavHost(nav, startDestination = if (loggedIn == true) "list" else "login") {
                            composable("login") { LoginScreen(onSuccess = { nav.navigate("list") { popUpTo("login") { inclusive = true } } }) }
                            composable("list") {
                                LaureatesScreen(
                                    onOpen = { nav.navigate("detail/${it.id}") },
                                    onFavorites = { nav.navigate("favorites") },
                                    onLogout = { nav.navigate("login") { popUpTo(0) { inclusive = true } } }
                                )
                            }
                            composable("detail/{id}") { e -> DetailScreen(e.arguments?.getString("id")?.toIntOrNull() ?: 0, onBack = { nav.popBackStack() }) }
                            composable("favorites") { FavoritesScreen(onBack = { nav.popBackStack() }) }
                        }
                    }
                }
            }
        }
    }
}
