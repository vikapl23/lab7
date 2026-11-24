package com.lab.vibrationanalyzer.presentation.common.components

import com.lab.vibrationanalyzer.presentation.main.components.icon
import com.lab.vibrationanalyzer.presentation.theme.color

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.lab.vibrationanalyzer.presentation.theme.StatusColors
import com.lab.vibrationanalyzer.presentation.theme.VibrationAnalyzerTheme

/**
 * Велика кольорова картка стану (градієнт кольору статусу, білий текст).
 * Використовується для «Стан системи», «Стан вібрації», «Хмарна синхронізація».
 */
@Composable
fun HeroStatusCard(
    title: String,
    color: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    val gradient = Brush.linearGradient(listOf(color, color.copy(alpha = 0.78f)))
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(gradient, MaterialTheme.shapes.large)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Box(
                    Modifier
                        .size(44.dp)
                        .background(Color.White.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(icon, contentDescription = null, tint = Color.White) }
                Spacer(Modifier.width(14.dp))
            }
            Column {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge)
                if (subtitle != null) {
                    Text(subtitle, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        content()
    }
}

@Preview
@Composable
private fun HeroStatusCardPreview() {
    VibrationAnalyzerTheme {
        HeroStatusCard(
            title = "Стан системи: Норма",
            subtitle = "Вібрація в межах норми, тривог немає",
            color = StatusColors.Normal,
            icon = Icons.Outlined.CheckCircle
        )
    }
}
