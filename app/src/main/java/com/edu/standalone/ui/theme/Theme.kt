package com.edu.standalone.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

private val LocalTaskStatusColors = staticCompositionLocalOf { LightTaskStatusColors }

internal val taskStatusColors: TaskStatusColors
    @Composable get() = LocalTaskStatusColors.current

@Composable
fun StandAloneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }

    val statusColors = if (darkTheme) DarkTaskStatusColors else LightTaskStatusColors
    CompositionLocalProvider(LocalTaskStatusColors provides statusColors) {
        MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
    }
}
