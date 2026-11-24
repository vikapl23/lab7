package com.lab.vibrationanalyzer.presentation.common.snackbar

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** SnackbarHost, що розрізняє помилки та інформаційні повідомлення (AppSnackbarVisuals). */
@Composable
fun AppSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data ->
        val isError = (data.visuals as? AppSnackbarVisuals)?.isError == true
        AppSnackbar(
            message = data.visuals.message,
            isError = isError,
            onDismiss = if (data.visuals.withDismissAction) data::dismiss else null
        )
    }
}
