package com.lab.vibrationanalyzer.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lab.vibrationanalyzer.R

/** Inter — основний шрифт інтерфейсу (res/font, ліцензія SIL OFL 1.1). */
val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

/** JetBrains Mono Bold — великі числа (RMS, лічильники): цифри однакової ширини не «стрибають». */
val NumberFontFamily = FontFamily(
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold)
)

private val Base = Typography()

val AppTypography = Typography(
    displayLarge = Base.displayLarge.copy(fontFamily = InterFontFamily),
    displayMedium = Base.displayMedium.copy(fontFamily = InterFontFamily),
    displaySmall = Base.displaySmall.copy(fontFamily = InterFontFamily),
    headlineLarge = Base.headlineLarge.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Bold),
    headlineMedium = Base.headlineMedium.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Bold),
    headlineSmall = Base.headlineSmall.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Bold),
    titleLarge = Base.titleLarge.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold),
    titleMedium = Base.titleMedium.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold),
    titleSmall = Base.titleSmall.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold),
    bodyLarge = Base.bodyLarge.copy(fontFamily = InterFontFamily),
    bodyMedium = Base.bodyMedium.copy(fontFamily = InterFontFamily),
    bodySmall = Base.bodySmall.copy(fontFamily = InterFontFamily),
    labelLarge = Base.labelLarge.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold),
    labelMedium = Base.labelMedium.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium),
    labelSmall = Base.labelSmall.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium)
)

/** Додаткові стилі, яких немає в Material Typography. */
object AppTextStyles {
    /** Велике число на плитці метрики. */
    val metric = TextStyle(fontFamily = NumberFontFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 30.sp)

    /** Середнє число (осі X/Y/Z, лічильники). */
    val metricSmall = TextStyle(fontFamily = NumberFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 22.sp)

    /** Код, JSON, журнали. */
    val code = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp)

    /** Рядки терміналу BLE. */
    val terminal = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 14.sp)
}
