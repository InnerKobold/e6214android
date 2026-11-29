package com.evanlands.e621browser.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object LiquidGlassColors {
    val DeepNavyTop = Color(0xFF0A1224)
    val DeepNavyMid = Color(0xFF0F1C36)
    val DeepNavyBottom = Color(0xFF0A1429)

    val PanelBase = Color(0xD117243D)
    val PanelElevated = Color(0xEB1B2B47)
    val SurfaceDark = Color(0xFF101B30)

    val Cyan = Color(0xFF22D3EE)
    val AccentBlue = Color(0xFF1F8CF2)
    val Purple = Color(0xFFA855F7)
    val DeepPurple = Color(0xFF6B47E0)
    val Pink = Color(0xFFFF4F8B)
    val Orange = Color(0xFFFF9F0A)
    val Green = Color(0xFF34C759)
    val Red = Color(0xFFFF453A)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
}

private val E621DarkColorScheme = darkColorScheme(
    primary = LiquidGlassColors.Cyan,
    onPrimary = Color(0xFF04131E),
    primaryContainer = Color(0xFF0F3B57),
    onPrimaryContainer = Color(0xFFD6F6FF),
    secondary = LiquidGlassColors.Purple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF321E54),
    onSecondaryContainer = Color(0xFFEFDFFF),
    tertiary = LiquidGlassColors.Pink,
    onTertiary = Color.White,
    background = LiquidGlassColors.DeepNavyTop,
    onBackground = LiquidGlassColors.TextPrimary,
    surface = LiquidGlassColors.SurfaceDark,
    onSurface = LiquidGlassColors.TextPrimary,
    surfaceVariant = Color(0xFF1A2842),
    onSurfaceVariant = LiquidGlassColors.TextSecondary,
    outline = Color.White.copy(alpha = 0.22f),
    outlineVariant = Color.White.copy(alpha = 0.12f),
    error = LiquidGlassColors.Red
)

@Composable
fun E621BrowserTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = E621DarkColorScheme,
        content = content
    )
}

@Composable
fun LiquidGlassCanvasBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        LiquidGlassColors.DeepNavyTop,
                        LiquidGlassColors.DeepNavyMid,
                        LiquidGlassColors.DeepNavyBottom
                    ),
                    start = Offset.Zero,
                    end = Offset(1400f, 1800f)
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1F8CF2).copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(120f, 140f),
                    radius = 900f
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF6B47E0).copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(1200f, 900f),
                    radius = 850f
                )
            ),
        content = content
    )
}

fun Modifier.liquidGlassPanel(
    cornerRadius: Dp = 16.dp,
    tint: Color = Color.White,
    tintOpacity: Float = 0.04f,
    isSelected: Boolean = false
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (isSelected) {
        Brush.linearGradient(
            listOf(
                LiquidGlassColors.Cyan.copy(alpha = 0.95f),
                LiquidGlassColors.AccentBlue.copy(alpha = 0.80f),
                LiquidGlassColors.Cyan.copy(alpha = 0.65f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.18f)
            )
        )
    }
    return this
        .clip(shape)
        .background(LiquidGlassColors.PanelBase, shape)
        .background(
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.12f),
                    tint.copy(alpha = tintOpacity),
                    Color.Transparent
                )
            ),
            shape
        )
        .border(width = if (isSelected) 2.dp else 1.dp, brush = borderBrush, shape = shape)
}

fun Modifier.liquidGlassCapsule(
    isActive: Boolean = false,
    tint: Color = LiquidGlassColors.Cyan
): Modifier {
    val shape = CircleShape
    val fillBrush = if (isActive) {
        Brush.verticalGradient(
            listOf(tint.copy(alpha = 0.52f), tint.copy(alpha = 0.28f))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.05f))
        )
    }
    val borderBrush = if (isActive) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.65f),
                tint.copy(alpha = 0.85f),
                Color.White.copy(alpha = 0.35f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.10f),
                Color.White.copy(alpha = 0.18f)
            )
        )
    }
    return this
        .clip(shape)
        .background(fillBrush, shape)
        .border(width = if (isActive) 1.3.dp else 0.9.dp, brush = borderBrush, shape = shape)
}

@Composable
fun LiquidGlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isProminent: Boolean = false,
    tint: Color = LiquidGlassColors.Cyan,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
    shape: Shape = CircleShape,
    content: @Composable RowScope.() -> Unit
) {
    val containerColor = when {
        !enabled -> Color.White.copy(alpha = 0.05f)
        isProminent -> tint.copy(alpha = 0.42f)
        else -> Color.White.copy(alpha = 0.09f)
    }
    val borderColor = when {
        !enabled -> Color.White.copy(alpha = 0.12f)
        isProminent -> tint.copy(alpha = 0.85f)
        else -> Color.White.copy(alpha = 0.28f)
    }
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = shape,
        color = containerColor,
        border = BorderStroke(if (isProminent) 1.2.dp else 0.9.dp, borderColor),
        contentColor = if (enabled) LiquidGlassColors.TextPrimary else LiquidGlassColors.TextSecondary.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}
