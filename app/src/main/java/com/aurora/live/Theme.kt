package com.aurora.live

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

data class ThemeDef(val name: String, val c1: Color, val c2: Color, val c3: Color, val top: Color, val bottom: Color)
private fun th(n: String, a: Long, b: Long, c: Long, t: Long, bt: Long) = ThemeDef(
    n, Color(0xFF000000 or a), Color(0xFF000000 or b), Color(0xFF000000 or c), Color(0xFF000000 or t), Color(0xFF000000 or bt))

val THEMES = listOf(
    th("Aurora", 0x3B82F6, 0x8B5CF6, 0xD946EF, 0x0C0529, 0x040612),
    th("Ocean", 0x0EA5E9, 0x3B82F6, 0x06B6D4, 0x03111F, 0x020817),
    th("Sunset", 0xF97316, 0xEF4444, 0xEC4899, 0x1F0A12, 0x0B0408),
    th("Forest", 0x22C55E, 0x10B981, 0x84CC16, 0x04160D, 0x020A06),
    th("Neon", 0x22D3EE, 0x8B5CF6, 0xF43F5E, 0x08051A, 0x030308),
    th("Candy", 0xF472B6, 0xC084FC, 0x60A5FA, 0x1A0B2E, 0x0A0414),
    th("Lava", 0xEF4444, 0xF97316, 0xFACC15, 0x1C0505, 0x0A0202),
    th("Mint", 0x34D399, 0x2DD4BF, 0x38BDF8, 0x041A18, 0x020A0A),
    th("Rose Gold", 0xFB7185, 0xF9A8D4, 0xFDBA74, 0x1F0B12, 0x0C0508),
    th("Deep Blue", 0x1D4ED8, 0x6366F1, 0x38BDF8, 0x020617, 0x01030A),
    th("Cyberpunk", 0xFACC15, 0xEC4899, 0x06B6D4, 0x0A0A1F, 0x030308),
    th("Galaxy", 0x6366F1, 0xA855F7, 0xEC4899, 0x0B0620, 0x030212),
    th("Ice", 0xBAE6FD, 0x7DD3FC, 0xA5B4FC, 0x071724, 0x030B14),
    th("Emerald", 0x059669, 0x10B981, 0x6EE7B7, 0x021A12, 0x010A07),
    th("Ruby", 0xDC2626, 0xE11D48, 0xF43F5E, 0x1A0408, 0x0A0204),
    th("Gold", 0xF59E0B, 0xFBBF24, 0xFDE68A, 0x1A1204, 0x0A0702),
    th("Lavender", 0xA78BFA, 0xC4B5FD, 0xF0ABFC, 0x130B24, 0x07040F),
    th("Toxic", 0x84CC16, 0x22C55E, 0xFACC15, 0x0C1704, 0x050A02),
    th("Coral", 0xFB7185, 0xF97316, 0xFBBF24, 0x1F0D0A, 0x0C0504),
    th("Arctic", 0x22D3EE, 0x60A5FA, 0xE0F2FE, 0x04141C, 0x020A0F),
    th("Grape", 0x7C3AED, 0x9333EA, 0xDB2777, 0x12061F, 0x060210),
    th("Peach", 0xFDBA74, 0xFB923C, 0xF472B6, 0x1F1209, 0x0C0704),
    th("Steel", 0x94A3B8, 0x64748B, 0x38BDF8, 0x0B1220, 0x05080F),
    th("Vaporwave", 0x22D3EE, 0xC084FC, 0xF472B6, 0x120822, 0x060312),
    th("Mono", 0xE5E5E5, 0xA3A3A3, 0xFFFFFF, 0x0A0A0A, 0x000000)
)

object Pal {
    var index by mutableIntStateOf(0)
    val t: ThemeDef get() = THEMES[index.coerceIn(THEMES.indices)]
}
val Blue: Color get() = Pal.t.c1
val Purple: Color get() = Pal.t.c2
val Magenta: Color get() = Pal.t.c3
val AuroraBrush: Brush get() = Brush.linearGradient(listOf(Pal.t.c1, Pal.t.c2, Pal.t.c3))
val SoftA: Color get() = lerp(Pal.t.c2, Color.White, 0.55f)
val SoftB: Color get() = lerp(Pal.t.c3, Color.White, 0.5f)

@Composable
fun AuroraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(primary = Purple, secondary = Blue, tertiary = Magenta, background = Pal.t.bottom, surface = Pal.t.bottom, onBackground = Color.White, onSurface = Color.White),
        content = content
    )
}
