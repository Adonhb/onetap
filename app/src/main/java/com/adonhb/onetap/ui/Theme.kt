package com.adonhb.onetap.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 两套主题各自独立成一组 token（PRD §6.1），不是把浅色调暗得来的。
 * 深色四层灰对齐 shadcn/ui 的 neutral 分层：页面 → 底 → 卡 → 描边，每层差 4–6 个亮度值。
 * 必须中性：带暖显脏，带蓝会把绿和陶土衬灰。
 */
@Immutable
data class OneTapPalette(
    val bg: Color,
    val card: Color,
    val seg: Color,
    val hair: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val ok: Color,
    val pass: Color,
    val shadow: Color,
    val isDark: Boolean
)

val CreamPalette = OneTapPalette(
    bg = Color(0xFFFBF6EC),
    card = Color(0xFFFFFFFF),
    seg = Color(0xFFF2EADA),
    hair = Color(0xFFF0E7D8),
    ink = Color(0xFF3A342C),
    ink2 = Color(0xFF6E6357),
    ink3 = Color(0xFF8C8175),
    ok = Color(0xFF5F8A6E),
    pass = Color(0xFFBE7263),
    shadow = Color(0x1F6B5637),
    isDark = false
)

val NeutralDarkPalette = OneTapPalette(
    bg = Color(0xFF0E0E10),
    card = Color(0xFF17171A),
    seg = Color(0xFF1F1F23),
    hair = Color(0xFF252529),
    ink = Color(0xFFEDEDEF),
    ink2 = Color(0xFFA1A1AA),
    ink3 = Color(0xFF82828C),
    ok = Color(0xFF6EA87F),
    pass = Color(0xFFC28176),
    shadow = Color(0x66000000),
    isDark = true
)

val LocalPalette = staticCompositionLocalOf { CreamPalette }

val Palette: OneTapPalette
    @Composable get() = LocalPalette.current

object Shape {
    val card = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
    val row = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
    val cell = androidx.compose.foundation.shape.RoundedCornerShape(11.dp)
    val small = androidx.compose.foundation.shape.RoundedCornerShape(3.dp)
    val pill = androidx.compose.foundation.shape.RoundedCornerShape(percent = 50)
}

@Composable
fun OneTapTheme(mode: String, content: @Composable () -> Unit) {
    val dark = when (mode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val p = if (dark) NeutralDarkPalette else CreamPalette

    val scheme = if (dark) {
        darkColorScheme(
            primary = p.ok,
            background = p.bg,
            surface = p.card,
            onBackground = p.ink,
            onSurface = p.ink,
            onSurfaceVariant = p.ink2,
            outline = p.hair
        )
    } else {
        lightColorScheme(
            primary = p.ok,
            background = p.bg,
            surface = p.card,
            onBackground = p.ink,
            onSurface = p.ink,
            onSurfaceVariant = p.ink2,
            outline = p.hair
        )
    }

    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalPalette provides p, content = content)
    }
}
