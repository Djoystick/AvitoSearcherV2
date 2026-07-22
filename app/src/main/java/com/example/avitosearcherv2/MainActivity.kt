package com.example.avitosearcherv2

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.avitosearcherv2.data.local.dao.LogDao
import com.example.avitosearcherv2.data.local.dao.SearchDao
import com.example.avitosearcherv2.data.local.entity.SearchQueryEntity
import com.example.avitosearcherv2.ui.screens.*
import com.example.avitosearcherv2.ui.theme.AvitoSearcherTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

sealed class Screen {
    object Main : Screen()
    data class Create(val initialUrl: String = "") : Screen()
    object Settings : Screen()
    object LogCat : Screen()
    object Browser : Screen()
    data class SearchResults(val queryId: Int) : Screen()
}

class MainActivity : ComponentActivity() {

    private val searchDao: SearchDao by inject()
    private val logDao: LogDao by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Check for OTA updates
        com.example.avitosearcherv2.utils.OtaUpdateManager.checkForUpdates(this)

        // Request notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerForActivityResult(ActivityResultContracts.RequestPermission()) {}.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        // Handle incoming intents (like shared URLs)
        val initialUrl = handleIntent(intent)

        setContent {
            AvitoSearcherTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var currentScreen by remember { mutableStateOf<Screen>(Screen.Main) }
                    
                    // State collections
                    var queries by remember { mutableStateOf(emptyList<SearchQueryEntity>()) }
                    var logs by remember { mutableStateOf(emptyList<com.example.avitosearcherv2.data.local.entity.LogEntity>()) }

                    // Collect DB flows
                    LaunchedEffect(Unit) {
                        launch {
                            searchDao.getAllQueriesFlow().collectLatest { queries = it }
                        }
                        launch {
                            logDao.getRecentLogsFlow().collectLatest { logs = it }
                        }
                    }
                    
                    // Initial Screen routing based on intent
                    LaunchedEffect(initialUrl) {
                        if (initialUrl != null) {
                            currentScreen = Screen.Create(initialUrl)
                        }
                    }

                    Crossfade(targetState = currentScreen) { screen ->
                        when (screen) {
                            Screen.Main -> MainScreen(
                                queries = queries,
                                onFabClick = { currentScreen = Screen.Create() },
                                onSettingsClick = { currentScreen = Screen.Settings },
                                onLogCatClick = { currentScreen = Screen.LogCat },
                                onQueryClick = { query ->
                                    currentScreen = Screen.SearchResults(query.id)
                                },
                                onQueryToggle = { query, isActive ->
                                    lifecycleScope.launch {
                                        searchDao.updateQueryActiveStatus(query.id, isActive)
                                    }
                                },
                                onStopAllClick = {
                                    lifecycleScope.launch {
                                        searchDao.updateAllQueriesActiveStatus(false)
                                        Toast.makeText(this@MainActivity, "Все поиски остановлены", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onStartAllClick = {
                                    lifecycleScope.launch {
                                        searchDao.updateAllQueriesActiveStatus(true)
                                        Toast.makeText(this@MainActivity, "Все поиски запущены", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                            is Screen.Create -> CreateScreen(
                                onBack = { currentScreen = Screen.Main },
                                onSave = { title, url ->
                                    lifecycleScope.launch {
                                        searchDao.insertQuery(SearchQueryEntity(title = title, queryUrl = url, isActive = true))
                                        currentScreen = Screen.Main
                                        Toast.makeText(this@MainActivity, "Поиск '$title' сохранен", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onOpenBrowser = {
                                    currentScreen = Screen.Browser
                                },
                                initialUrl = screen.initialUrl
                            )
                            Screen.Browser -> BrowserScreen(
                                onBack = { currentScreen = Screen.Create() },
                                onUrlSelected = { url ->
                                    currentScreen = Screen.Create(url)
                                }
                            )
                            Screen.Settings -> SettingsScreen(
                                searchDao = searchDao,
                                onBack = { currentScreen = Screen.Main }
                            )
                            Screen.LogCat -> LogCatScreen(
                                logs = logs,
                                onBack = { currentScreen = Screen.Main }
                            )
                            is Screen.SearchResults -> SearchResultScreen(
                                queryId = (screen as Screen.SearchResults).queryId,
                                searchDao = searchDao,
                                onBack = { currentScreen = Screen.Main }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun handleIntent(intent: Intent?): String? {
        if (intent == null) return null
        
        val action = intent.action
        val data = intent.data
        val type = intent.type

        if (Intent.ACTION_SEND == action && type != null) {
            if ("text/plain" == type) {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (sharedText != null) {
                    val matcher = android.util.Patterns.WEB_URL.matcher(sharedText)
                    if (matcher.find()) {
                        return matcher.group()
                    }
                }
            }
        } else if (Intent.ACTION_VIEW == action && data != null) {
            return data.toString()
        }
        return null
    }
}
