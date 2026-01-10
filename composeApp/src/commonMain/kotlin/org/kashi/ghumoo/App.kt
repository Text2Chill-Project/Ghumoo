package org.kashi.ghumoo

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.kashi.ghumoo.presentation.screen.MainScreen
import org.kashi.ghumoo.di.appModule
import org.koin.compose.KoinApplication

@Composable
@Preview
fun App() {
    KoinApplication(application = {
        modules(appModule)
    }) {
        MaterialTheme {
            MainScreen()
        }
    }
}