package com.freegm.engine

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Режим экспортированной игры: если внутри APK есть assets/game.json, запускаем её сразу.
        val embedded = try {
            assets.open("game.json").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            null
        }
        if (embedded != null) {
            val project = Project.fromJson(JSONObject(embedded))
            setContentView(GameView(this, GameEngine(project, 0)))
            return
        }

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) { App() }
            }
        }
    }
}

@Composable
fun App() {
    var project by remember { mutableStateOf<Project?>(null) }
    val p = project
    if (p == null) ProjectList { project = it } else Editor(p) { project = null }
}
