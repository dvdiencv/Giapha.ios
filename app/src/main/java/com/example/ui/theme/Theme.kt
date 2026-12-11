package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val YouthfulWhiteColorScheme = lightColorScheme(
    primary = JadePrimary,
    onPrimary = Color.White,
    primaryContainer = JadeContainer,
    onPrimaryContainer = OnJadeContainer,
    secondary = MintSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = LacquerCrimson,
    onTertiary = Color.White,
    tertiaryContainer = LacquerCrimsonContainer,
    onTertiaryContainer = OnLacquerCrimsonContainer,
    background = PureWhite,
    onBackground = SlateInk,
    surface = PureWhite,
    onSurface = SlateInk,
    surfaceVariant = CoolCloudVariant,
    onSurfaceVariant = SlateMuted,
    outline = Color(0xFFCBD5E1),
    outlineVariant = HairlineSlate,
)

private val BaiVietShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun BaiVietTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = YouthfulWhiteColorScheme,
        typography = AppTypography,
        shapes = BaiVietShapes,
        content = content,
    )
}
