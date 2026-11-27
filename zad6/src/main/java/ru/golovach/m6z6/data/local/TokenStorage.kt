package ru.golovach.m6z6.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.store by preferencesDataStore(name = "auth")

class TokenStorage(private val ctx: Context) {
    private val KEY = stringPreferencesKey("jwt")
    suspend fun get(): String? = ctx.store.data.first()[KEY]
    suspend fun save(t: String) { ctx.store.edit { it[KEY] = t } }
    suspend fun clear() { ctx.store.edit { it.remove(KEY) } }
}
