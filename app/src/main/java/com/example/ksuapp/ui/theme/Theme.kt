package com.example.ksuapp.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = GastroPrimary,
    secondary = GastroSecondary,
    surface = GastroSurface,
    background = GastroBackground,
    onPrimary = Color.Black,
    onSurface = GastroTextPrimary,
    onBackground = GastroTextPrimary
)

private val LightColorScheme = lightColorScheme(
    primary = GastroPrimary,
    secondary = GastroSecondary,
    surface = GastroSurface,
    background = GastroBackground
)

@Composable
fun KSUAPPTheme(
    darkTheme: Boolean = false, // 🚀 改為 false，讓系統認為我們在亮色模式，防止自動反轉
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // 🚀 不論系統模式，始終使用我們定義的深色色版作為基礎
    val colorScheme = DarkColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
