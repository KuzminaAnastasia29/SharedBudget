package com.example.sharedbudget.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PrimaryBlue = Color(0xFF1E88E5)
val BackgroundLight = Color(0xFFF7F9FC)
val SurfaceWhite = Color(0xFFFFFFFF)
val IncomeGreen = Color(0xFF2E7D32)
val ExpenseRed = Color(0xFFD32F2F)
val TextPrimary = Color(0xFF1A1C1E)
val TextSecondary = Color(0xFF5F6368)

private val LightColors = lightColorScheme(
    primary = PrimaryBlue,
    background = BackgroundLight,
    surface = SurfaceWhite,
    onPrimary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = ExpenseRed
)

@Composable
fun SharedBudgetTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}