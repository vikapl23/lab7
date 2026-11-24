package com.lab.vibrationanalyzer.presentation.common.snackbar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/** Вигляд одного спливаючого повідомлення: інформаційне (темне) або помилка (червоне). */
@Composable
fun AppSnackbar(
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Snackbar(
        modifier = modifier.padding(12.dp),
        containerColor = if (isError) colors.errorContainer else colors.inverseSurface,
        contentColor = if (isError) colors.onErrorContainer else colors.inverseOnSurface,
        dismissAction = onDismiss?.let { dismiss ->
            { TextButton(onClick = dismiss) { Text("OK") } }
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.Info,
                contentDescription = null
            )
            Spacer(Modifier.width(10.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppSnackbarPreview() {
    VibrationAnalyzerTheme {
        Column {
            AppSnackbar("Правило «Сильний рух по осі X» збережено", isError = false)
            AppSnackbar("Something went wrong", isError = true, onDismiss = {})
        }
    }
}
