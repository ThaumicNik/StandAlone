package com.edu.standalone.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val LightCanvas = Color(0xFFF9F9F9)
private val LightInk = Color(0xFF17212A)
private val DarkInk = Color(0xFFE2E9E4)

internal val LightColorScheme = lightColorScheme(
    primary = Color(0xFF087D2A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F3DE),
    onPrimaryContainer = Color(0xFF103C1E),
    secondaryContainer = Color(0xFFDCECE0),
    onSecondaryContainer = Color(0xFF253D2C),
    background = LightCanvas,
    onBackground = LightInk,
    surface = Color.White,
    onSurface = LightInk,
    onSurfaceVariant = Color(0xFF596674),
    surfaceContainerLow = LightCanvas,
    surfaceContainer = Color(0xFFF0F0F0),
    surfaceContainerHigh = Color(0xFFE9EDE9),
    surfaceContainerHighest = Color(0xFFE1E7E2),
    outline = Color(0xFF5D5D5D),
    outlineVariant = Color(0xFFC5CDC7),
    error = Color(0xFFB91D17),
    errorContainer = Color(0xFFDFB1B1),
    onErrorContainer = Color(0xFF84150F)
)

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8FDC9C),
    onPrimary = Color(0xFF10391A),
    primaryContainer = Color(0xFF244C2D),
    onPrimaryContainer = Color(0xFFCAF4D1),
    secondaryContainer = Color(0xFF344C3A),
    onSecondaryContainer = Color(0xFFD5EAD9),
    background = Color(0xFF101511),
    onBackground = DarkInk,
    surface = Color(0xFF171D18),
    onSurface = DarkInk,
    onSurfaceVariant = Color(0xFFB9C6BE),
    surfaceContainerLow = Color(0xFF1B231D),
    surfaceContainer = Color(0xFF232C26),
    surfaceContainerHigh = Color(0xFF2C372F),
    surfaceContainerHighest = Color(0xFF354239),
    outline = Color(0xFF929E95),
    outlineVariant = Color(0xFF47554B),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF63302F),
    onErrorContainer = Color(0xFFFFDAD6)
)

internal data class StatusColors(val container: Color, val content: Color)

internal data class TaskStatusColors(
    val assigned: StatusColors,
    val inProgress: StatusColors,
    val done: StatusColors
)

internal val LightTaskStatusColors = TaskStatusColors(
    assigned = StatusColors(container = Color(0xFFF8E3C6), content = Color(0xFF795019)),
    inProgress = StatusColors(container = Color(0xFFB2CBD9), content = Color(0xFF1847BC)),
    done = StatusColors(container = Color(0xFFB8DCAE), content = Color(0xFF17682D))
)

internal val DarkTaskStatusColors = TaskStatusColors(
    assigned = StatusColors(container = Color(0xFF513B21), content = Color(0xFFFFDCA8)),
    inProgress = StatusColors(container = Color(0xFF263F55), content = Color(0xFFBEDFFF)),
    done = StatusColors(container = Color(0xFF25482D), content = Color(0xFFB9EDBF))
)
