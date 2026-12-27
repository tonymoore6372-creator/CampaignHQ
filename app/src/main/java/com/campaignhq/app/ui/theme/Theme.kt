package com.campaignhq.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = CampaignRed,
    onPrimary = Color.White,
    primaryContainer = CampaignGoldLight,
    onPrimaryContainer = CampaignBlack,
    secondary = CampaignGold,
    onSecondary = CampaignBlack,
    background = CampaignCream,
    onBackground = CampaignBlack,
    surface = Color.White,
    onSurface = CampaignBlack,
    error = CampaignRedDark
)

private val DarkColors = darkColorScheme(
    primary = CampaignGold,
    onPrimary = CampaignBlack,
    secondary = CampaignRed,
    onSecondary = Color.White,
    background = CampaignBlack,
    onBackground = CampaignCream,
    surface = Color(0xFF2A2A2A),
    onSurface = CampaignCream
)

@Composable
fun CampaignHQTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = CampaignTypography,
        content = content
    )
}
