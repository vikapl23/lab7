package com.lab.vibrationanalyzer.presentation.theme

import androidx.compose.ui.graphics.Color

// ЛР7. Власна палітра додатка («промисловий бірюзовий») замість динамічних кольорів системи:
// додаток виглядає однаково на всіх телефонах, а кольори статусів не губляться на фоні.

// Світла тема
internal val LightPrimary = Color(0xFF00696E)
internal val LightOnPrimary = Color(0xFFFFFFFF)
internal val LightPrimaryContainer = Color(0xFFA6EEF2)
internal val LightOnPrimaryContainer = Color(0xFF002022)
internal val LightSecondary = Color(0xFF3E5F8A)
internal val LightOnSecondary = Color(0xFFFFFFFF)
internal val LightSecondaryContainer = Color(0xFFD5E3FF)
internal val LightOnSecondaryContainer = Color(0xFF001C3A)
internal val LightTertiary = Color(0xFF8B5000)
internal val LightOnTertiary = Color(0xFFFFFFFF)
internal val LightTertiaryContainer = Color(0xFFFFDCBE)
internal val LightOnTertiaryContainer = Color(0xFF2C1600)
internal val LightError = Color(0xFFBA1A1A)
internal val LightErrorContainer = Color(0xFFFFDAD6)
internal val LightBackground = Color(0xFFF3F7F8)
internal val LightOnBackground = Color(0xFF161D1E)
internal val LightSurface = Color(0xFFF3F7F8)
internal val LightOnSurface = Color(0xFF161D1E)
internal val LightSurfaceVariant = Color(0xFFDAE4E5)
internal val LightOnSurfaceVariant = Color(0xFF3F4949)
internal val LightOutline = Color(0xFF6F7979)
internal val LightOutlineVariant = Color(0xFFBEC8C9)
internal val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
internal val LightSurfaceContainerLow = Color(0xFFFFFFFF)
internal val LightSurfaceContainer = Color(0xFFEAF0F1)
internal val LightSurfaceContainerHigh = Color(0xFFE4EAEB)
internal val LightSurfaceContainerHighest = Color(0xFFDEE4E5)

// Темна тема
internal val DarkPrimary = Color(0xFF4FD8DE)
internal val DarkOnPrimary = Color(0xFF003739)
internal val DarkPrimaryContainer = Color(0xFF004F53)
internal val DarkOnPrimaryContainer = Color(0xFFA6EEF2)
internal val DarkSecondary = Color(0xFFA8C8F8)
internal val DarkOnSecondary = Color(0xFF07305A)
internal val DarkSecondaryContainer = Color(0xFF254771)
internal val DarkOnSecondaryContainer = Color(0xFFD5E3FF)
internal val DarkTertiary = Color(0xFFFFB870)
internal val DarkOnTertiary = Color(0xFF4A2800)
internal val DarkTertiaryContainer = Color(0xFF693C00)
internal val DarkOnTertiaryContainer = Color(0xFFFFDCBE)
internal val DarkError = Color(0xFFFFB4AB)
internal val DarkErrorContainer = Color(0xFF93000A)
internal val DarkBackground = Color(0xFF0E1415)
internal val DarkOnBackground = Color(0xFFDDE4E4)
internal val DarkSurface = Color(0xFF0E1415)
internal val DarkOnSurface = Color(0xFFDDE4E4)
internal val DarkSurfaceVariant = Color(0xFF3F4949)
internal val DarkOnSurfaceVariant = Color(0xFFBEC8C9)
internal val DarkOutline = Color(0xFF899393)
internal val DarkOutlineVariant = Color(0xFF3F4949)
internal val DarkSurfaceContainerLowest = Color(0xFF090F10)
internal val DarkSurfaceContainerLow = Color(0xFF161D1E)
internal val DarkSurfaceContainer = Color(0xFF1A2122)
internal val DarkSurfaceContainerHigh = Color(0xFF252B2C)
internal val DarkSurfaceContainerHighest = Color(0xFF2F3637)

/**
 * Кольори станів системи. Однакові у світлій і темній темі, щоб «червоний = тривога»
 * читався завжди. Використовуються індикаторами, плашками і графіками.
 */
object StatusColors {
    val Normal = Color(0xFF2E9E5B)     // норма, успіх, підключено
    val Warning = Color(0xFFF08C1A)    // увага, очікування, черга
    val Critical = Color(0xFFE5484D)   // тривога, помилка, немає зв'язку
    val Info = Color(0xFF3B82F6)       // хмара, BLE-команди
    val Ai = Color(0xFF8E5CF7)         // рішення моделі ШІ
    val Rule = Color(0xFF0EA5A5)       // smart-правила користувача
    val Manual = Color(0xFFE6A700)     // ручне керування
    val Muted = Color(0xFF94A3A5)      // вимкнено / невідомо

    // Термінал BLE
    val TerminalBackground = Color(0xFF0F1720)
    val TerminalText = Color(0xFFCFD8DC)
    val TerminalTx = Color(0xFF4FC3F7)
    val TerminalRx = Color(0xFF81C784)
    val TerminalSys = Color(0xFFB0BEC5)
    val TerminalErr = Color(0xFFE57373)
}
