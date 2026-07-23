package com.example.myexpenses.core.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

// ─── Surface scale ─────────────────────────────────────────
val BgBase    = Color(0xFF0A0A0A)
val BgElev1   = Color(0xFF0E0E0E)
val BgElev2   = Color(0xFF141414)
val BgElev3   = Color(0xFF161616)
val BgElev4   = Color(0xFF1A1A1A)
val BgElev5   = Color(0xFF1C1C1C)

val BorderSubtle  = Color(0xFF1A1A1A)
val BorderDefault = Color(0xFF222222)
val BorderStrong  = Color(0xFF333333)

val TextPrimary   = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFCCCCCC)
val TextTertiary  = Color(0xFF888888)
val TextMuted     = Color(0xFF666666)
val TextFaint     = Color(0xFF555555)
val TextDisabled  = Color(0xFF444444)

// ─── Accent presets (user-selectable) ──────────────────────
object Accents {
    val Amber  = Color(0xFFF2B23A)
    val Green  = Color(0xFF3BC97A)
    val Violet = Color(0xFFA086F5)
    val Cyan   = Color(0xFF6FCDDB)
    val Pink   = Color(0xFFE889B0)
}

// ─── Semantic ────────────────────────────────────────────────
val Success = Color(0xFF3BC97A)
val Danger  = Color(0xFFF08877)

// ─── Category tones — derived from an OKLCH hue (0..360) ────
//
// Every category (default or user-created) carries a single `tone` hue; all
// of its tints are computed from it so new categories are consistently
// themed with zero per-category color tables.
//
//   bg    oklch(0.30 0.09 h) — glyph disc / hero backgrounds
//   fg    oklch(0.85 0.12 h) — labels, legends, bar fills
//   chart oklch(0.72 0.16 h) — donut segments, trend lines

data class CategoryTone(val bg: Color, val fg: Color, val chart: Color)

fun categoryTone(hue: Int): CategoryTone = CategoryTone(
    bg    = oklch(0.30f, 0.09f, hue.toFloat()),
    fg    = oklch(0.85f, 0.12f, hue.toFloat()),
    chart = oklch(0.72f, 0.16f, hue.toFloat()),
)

/**
 * OKLCH → sRGB. Standard OKLab transform (Björn Ottosson); out-of-gamut
 * channels are clamped, which is fine at the lightness/chroma pairs we use.
 */
fun oklch(l: Float, c: Float, hDeg: Float): Color {
    val hRad = Math.toRadians(hDeg.toDouble())
    val a = (c * kotlin.math.cos(hRad)).toFloat()
    val b = (c * kotlin.math.sin(hRad)).toFloat()

    val l1 = l + 0.3963377774f * a + 0.2158037573f * b
    val m1 = l - 0.1055613458f * a - 0.0638541728f * b
    val s1 = l - 0.0894841775f * a - 1.2914855480f * b

    val l3 = l1 * l1 * l1
    val m3 = m1 * m1 * m1
    val s3 = s1 * s1 * s1

    val rLin = +4.0767416621f * l3 - 3.3077115913f * m3 + 0.2309699292f * s3
    val gLin = -1.2684380046f * l3 + 2.6097574011f * m3 - 0.3413193965f * s3
    val bLin = -0.0041960863f * l3 - 0.7034186147f * m3 + 1.7076147010f * s3

    fun toSrgb(x: Float): Float {
        val v = x.coerceIn(0f, 1f)
        return if (v <= 0.0031308f) v * 12.92f
        else 1.055f * v.toDouble().pow(1.0 / 2.4).toFloat() - 0.055f
    }
    return Color(toSrgb(rLin), toSrgb(gLin), toSrgb(bLin))
}

// ─── AppColors — backward-compat wrapper ────────────────────
object AppColors {
    val Background       = BgBase
    val SurfaceCard      = BgElev2
    val SurfaceElevated  = BgElev4
    val Primary          = Accents.Amber
    val PrimaryDim       = Color(0xFFC4902E)
    val PrimaryContainer = Color(0xFF2A1F0A)
    val Income           = Success
    val IncomeContainer  = Color(0xFF0F2A1A)
    val Expense          = Danger
    val ExpenseContainer = Color(0xFF2A110D)
    val Saving           = Accents.Cyan
    val Warning          = Accents.Amber
    val TextPrimary      = Color(0xFFFFFFFF)
    val TextSecondary    = Color(0xFFCCCCCC)
    val TextDisabled     = Color(0xFF444444)
    val Border           = BorderDefault
    val Divider          = BorderSubtle
    val ChartColors = listOf(
        Accents.Amber, Success, Accents.Violet, Accents.Cyan, Accents.Pink,
        categoryTone(200).fg, categoryTone(25).fg, categoryTone(80).fg,
        categoryTone(0).fg, categoryTone(280).fg,
        categoryTone(300).fg, categoryTone(250).fg,
    )
}
