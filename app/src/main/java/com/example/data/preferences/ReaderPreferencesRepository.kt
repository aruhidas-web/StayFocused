package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ReaderThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class WorkspaceMode {
    LIBRARY_FOLDER,
    SELECTED_BOOK,
    EMPTY_WORKSPACE
}

private val Context.readerDataStore: DataStore<Preferences> by preferencesDataStore(name = "reader_prefs")

class ReaderPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SAMPLE_SEEDED = booleanPreferencesKey("sample_seeded")
        val HAS_COMPLETED_WELCOME = booleanPreferencesKey("has_completed_welcome")
        val LIBRARY_FOLDER_URI = stringPreferencesKey("library_folder_uri")
        val WORKSPACE_MODE = stringPreferencesKey("workspace_mode")
    }

    val themeMode: Flow<ReaderThemeMode> = context.readerDataStore.data.map { prefs ->
        when (prefs[Keys.THEME_MODE]) {
            ReaderThemeMode.DARK.name -> ReaderThemeMode.DARK
            else -> ReaderThemeMode.SEPIA
        }
    }

    val hasCompletedWelcome: Flow<Boolean> = context.readerDataStore.data.map { prefs ->
        prefs[Keys.HAS_COMPLETED_WELCOME] ?: false
    }

    val libraryFolderUri: Flow<String?> = context.readerDataStore.data.map { prefs ->
        prefs[Keys.LIBRARY_FOLDER_URI]
    }

    val workspaceMode: Flow<WorkspaceMode?> = context.readerDataStore.data.map { prefs ->
        val raw = prefs[Keys.WORKSPACE_MODE] ?: return@map null
        runCatching { WorkspaceMode.valueOf(raw) }.getOrNull()
    }

    suspend fun setThemeMode(mode: ReaderThemeMode) {
        context.readerDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun toggleThemeMode() {
        val current = themeMode.first()
        val next = if (current == ReaderThemeMode.SEPIA) ReaderThemeMode.DARK else ReaderThemeMode.SEPIA
        setThemeMode(next)
    }

    suspend fun isSampleSeeded(): Boolean {
        return context.readerDataStore.data.first()[Keys.SAMPLE_SEEDED] ?: false
    }

    suspend fun markSampleSeeded() {
        context.readerDataStore.edit { prefs ->
            prefs[Keys.SAMPLE_SEEDED] = true
        }
    }

    suspend fun completeWelcomeWithFolder(folderUri: String) {
        context.readerDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_WELCOME] = true
            prefs[Keys.LIBRARY_FOLDER_URI] = folderUri
            prefs[Keys.WORKSPACE_MODE] = WorkspaceMode.LIBRARY_FOLDER.name
        }
    }

    suspend fun completeWelcomeWithBook() {
        context.readerDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_WELCOME] = true
            prefs[Keys.WORKSPACE_MODE] = WorkspaceMode.SELECTED_BOOK.name
        }
    }

    suspend fun completeWelcomeEmptyWorkspace() {
        context.readerDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_WELCOME] = true
            prefs.remove(Keys.LIBRARY_FOLDER_URI)
            prefs[Keys.WORKSPACE_MODE] = WorkspaceMode.EMPTY_WORKSPACE.name
        }
    }
}
