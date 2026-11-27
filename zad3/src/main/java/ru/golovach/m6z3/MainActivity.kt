package ru.golovach.m6z3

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
import ru.golovach.m6z3.di.AppModule
import ru.golovach.m6z3.presentation.detail.UserDetailScreen
import ru.golovach.m6z3.presentation.login.LoginScreen
import ru.golovach.m6z3.presentation.users.UsersListScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppModule.init(this)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    // если токен уже сохранён в DataStore — сразу на список пользователей
                    val loggedIn by produceState<Boolean?>(null) { value = AppModule.checkAuth() }
                    when (loggedIn) {
                        null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        else -> AppNav(start = if (loggedIn == true) "users" else "login")
                    }
                }
            }
        }
    }
}

@Composable
fun AppNav(start: String) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = start) {
        composable("login") {
            LoginScreen(onSuccess = { nav.navigate("users") { popUpTo("login") { inclusive = true } } })
        }
        composable("users") { UsersListScreen(onOpen = { nav.navigate("user/${it.id}") }) }
        composable("user/{id}") { e ->
            UserDetailScreen(
                id = e.arguments?.getString("id")?.toIntOrNull() ?: 0,
                onBack = { nav.popBackStack() },
                onLoggedOut = { nav.navigate("login") { popUpTo(0) { inclusive = true } } }
            )
        }
    }
}
