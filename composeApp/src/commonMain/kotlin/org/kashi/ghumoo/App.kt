package org.kashi.ghumoo

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.kashi.ghumoo.di.initKoin
import org.kashi.ghumoo.presentation.screen.MainScreen
import org.koin.compose.KoinContext

@Composable
@Preview
fun App() {
    initKoin()
    KoinContext {
        MaterialTheme {
            MainScreen()
        }
    }
}
