package com.lab.vibrationanalyzer.presentation.common.snackbar

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals

/**
 * ЛР7. Спливаюче повідомлення з ознакою «помилка».
 * Помилки показуються червоним і довше; текст для технічних помилок уже замінено
 * на «Something went wrong» у ViewModel (ErrorHandler), а оригінал пішов у Logcat.
 */
data class AppSnackbarVisuals(
    override val message: String,
    val isError: Boolean
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = true
    override val duration: SnackbarDuration = if (isError) SnackbarDuration.Long else SnackbarDuration.Short
}

suspend fun SnackbarHostState.showInfo(text: String) {
    showSnackbar(AppSnackbarVisuals(text, isError = false))
}

suspend fun SnackbarHostState.showError(text: String) {
    showSnackbar(AppSnackbarVisuals(text, isError = true))
}
