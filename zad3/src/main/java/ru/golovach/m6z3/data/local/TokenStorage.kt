package ru.golovach.m6z3.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.authStore by preferencesDataStore(name = "auth")

// Хранение токена в Preferences DataStore
class TokenStorage(private val ctx: Context) {
    private val KEY = stringPreferencesKey("token")
    val token: Flow<String?> = ctx.authStore.data.map { it[KEY] }
    suspend fun get(): String? = token.first()
    suspend fun save(t: String) { ctx.authStore.edit { it[KEY] = t } }
    suspend fun clear() { ctx.authStore.edit { it.remove(KEY) } }
}
