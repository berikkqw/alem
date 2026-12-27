package kz.afisha.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.util.Consumer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.afisha.app.data.ThemeMode
import kz.afisha.app.remind.Reminders
import kz.afisha.app.ui.AfishaTheme
import kz.afisha.app.ui.AppRoot
import kz.afisha.app.ui.AppViewModel
import kz.afisha.app.ui.LocalStrings
import kz.afisha.app.ui.Strings

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openFrom(intent)
        addOnNewIntentListener(Consumer { openFrom(it) })

        setContent {
            val russian by viewModel.russian.collectAsStateWithLifecycle()
            val theme by viewModel.theme.collectAsStateWithLifecycle()
            val strings = remember(russian) { Strings(russian) }
            val dark = when (theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Қосымшадағы режим телефондағыдан бөлек болса да, жүйе жолағының белгілері оқылады
            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            CompositionLocalProvider(LocalStrings provides strings) {
                AfishaTheme(dark) { AppRoot(viewModel, dark) }
            }
        }
    }

    /** Хабарламаны басқанда сол іс-шараның беті ашылады. */
    private fun openFrom(intent: Intent?) {
        intent?.getStringExtra(Reminders.EXTRA_EVENT)?.let(viewModel::open)
    }
}
