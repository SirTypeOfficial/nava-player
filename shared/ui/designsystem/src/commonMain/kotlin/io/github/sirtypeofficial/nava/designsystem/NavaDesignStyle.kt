// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

/**
 * The nine runtime styles. [ImmersiveAudio] is the default.
 * Components read [NavaVariants], not the style name.
 */
enum class NavaDesignStyle(val id: String) {
    ImmersiveAudio("immersive_audio"),
    Material3("material3"),
    Fluent2("fluent2"),
    Cupertino("cupertino"),
    LiquidGlass("liquid_glass"),
    DarkMinimal("dark_minimal"),
    Aurora("aurora"),
    Bento("bento"),
    Retro("retro"),
    ;

    /** Spacing multiplier baked into the style, before the user's density setting. */
    val densityFactor: Float
        get() = when (this) {
            Fluent2 -> NavaDensity.Compact.scale
            DarkMinimal -> NavaDensity.Spacious.scale
            else -> NavaDensity.Comfortable.scale
        }

    /** Glass slider value applied when the user picks this style. */
    val defaultGlass: Float
        get() = when (this) {
            Cupertino -> NavaGlassIntensity.RECIPE
            LiquidGlass -> NavaGlassIntensity.MAX
            else -> NavaGlassIntensity.MIN
        }

    companion object {
        fun fromId(id: String?): NavaDesignStyle = entries.firstOrNull { it.id == id } ?: ImmersiveAudio
    }
}

enum class NavaDensity(val id: String, val scale: Float) {
    Compact("compact", 0.85f),
    Comfortable("comfortable", 1f),
    Spacious("spacious", 1.15f),
    ;

    companion object {
        fun fromId(id: String?): NavaDensity = entries.firstOrNull { it.id == id } ?: Comfortable
    }
}

/** The four animation steps. 0 matches reduce-motion. */
object NavaAnimationIntensity {
    const val OFF = 0f
    const val REDUCED = 0.6f
    const val DEFAULT = 1f
    const val EXPRESSIVE = 1.25f
    const val MIN = OFF
    const val MAX = EXPRESSIVE

    fun clamp(value: Float): Float = if (value.isFinite()) value.coerceIn(MIN, MAX) else DEFAULT

    fun nearest(value: Float): Float {
        val steps = floatArrayOf(OFF, REDUCED, DEFAULT, EXPRESSIVE)
        val clamped = clamp(value)
        return steps.minBy { kotlin.math.abs(it - clamped) }
    }
}

enum class NavIndicator { Rule, TonalPill }

enum class HeaderVariant { ArtGradient, Flat, AuroraMesh }

enum class ButtonVariant { SoftCircle, StrokeCircle }

enum class SheetVariant { Opaque, Hairline }

enum class ListVariant { Compact, GroupedInset }

enum class HomeVariant { Shelves, Bento }

enum class PressVariant { Scale, Opacity }

data class NavaVariants(
    val navigation: NavIndicator,
    val header: HeaderVariant,
    val buttons: ButtonVariant,
    val sheet: SheetVariant,
    val list: ListVariant,
    val home: HomeVariant,
    val press: PressVariant,
    val glow: Boolean,
    val shadowDp: Float,
    val sheetShadowDp: Float,
    val hairline: Boolean,
    val scanline: Boolean,
    val auroraLoop: Boolean,
    val chromeUsesSecondary: Boolean,
    val decorativeLoopMs: Int,
)

fun navaVariants(style: NavaDesignStyle, reduceMotion: Boolean): NavaVariants {
    val scanline = style == NavaDesignStyle.Retro && !reduceMotion
    val aurora = style == NavaDesignStyle.Aurora
    return when (style) {
        NavaDesignStyle.ImmersiveAudio -> baseVariants().copy(glow = true)
        NavaDesignStyle.Material3 -> baseVariants().copy(navigation = NavIndicator.TonalPill, glow = false)
        NavaDesignStyle.Fluent2 -> baseVariants().copy(
            press = PressVariant.Opacity,
            sheet = SheetVariant.Hairline,
            glow = false,
            shadowDp = 2f,
            sheetShadowDp = 8f,
            hairline = true,
        )
        NavaDesignStyle.Cupertino -> baseVariants().copy(list = ListVariant.GroupedInset, glow = false)
        NavaDesignStyle.LiquidGlass -> baseVariants().copy(glow = false)
        NavaDesignStyle.DarkMinimal -> baseVariants().copy(
            header = HeaderVariant.Flat,
            glow = false,
            chromeUsesSecondary = false,
        )
        NavaDesignStyle.Aurora -> baseVariants().copy(
            header = HeaderVariant.AuroraMesh,
            glow = false,
            auroraLoop = true,
            decorativeLoopMs = if (reduceMotion) 0 else 10_000,
        )
        NavaDesignStyle.Bento -> baseVariants().copy(home = HomeVariant.Bento, glow = false)
        NavaDesignStyle.Retro -> baseVariants().copy(
            buttons = ButtonVariant.StrokeCircle,
            glow = false,
            scanline = scanline,
        )
    }.let { variants ->
        if (aurora && reduceMotion) variants.copy(decorativeLoopMs = 0) else variants
    }
}

private fun baseVariants(): NavaVariants = NavaVariants(
    navigation = NavIndicator.Rule,
    header = HeaderVariant.ArtGradient,
    buttons = ButtonVariant.SoftCircle,
    sheet = SheetVariant.Opaque,
    list = ListVariant.Compact,
    home = HomeVariant.Shelves,
    press = PressVariant.Scale,
    glow = false,
    shadowDp = 0f,
    sheetShadowDp = 0f,
    hairline = false,
    scanline = false,
    auroraLoop = false,
    chromeUsesSecondary = true,
    decorativeLoopMs = 0,
)
