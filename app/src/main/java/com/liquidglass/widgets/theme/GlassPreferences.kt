package com.liquidglass.widgets.theme

import android.content.Context
import android.graphics.Color
import androidx.core.content.edit

enum class GlassStyle(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val fillTop: Int,
    val fillBottom: Int,
    val rimTopLeft: Int,
    val rimBottomRight: Int,
    val accentColor: Int,
    val primaryTextColor: Int,
    val secondaryTextColor: Int
) {
    CRYSTAL_FROST(
        id = "crystal_frost",
        displayName = "Cristal Puro",
        subtitle = "Vidrio claro con brillo especular blanco",
        fillTop = Color.argb(120, 245, 250, 255),
        fillBottom = Color.argb(65, 200, 222, 255),
        rimTopLeft = Color.argb(225, 255, 255, 255),
        rimBottomRight = Color.argb(110, 175, 225, 255),
        accentColor = Color.parseColor("#7DE8FF"),
        primaryTextColor = Color.parseColor("#FFFFFFFF"),
        secondaryTextColor = Color.parseColor("#DCEBF5FF")
    ),
    OBSIDIAN(
        id = "obsidian",
        displayName = "Obsidiana",
        subtitle = "Cristal oscuro ahumado con borde plateado",
        fillTop = Color.argb(165, 30, 38, 56),
        fillBottom = Color.argb(135, 14, 18, 28),
        rimTopLeft = Color.argb(190, 255, 255, 255),
        rimBottomRight = Color.argb(85, 130, 165, 230),
        accentColor = Color.parseColor("#8AB4FF"),
        primaryTextColor = Color.parseColor("#FFF8FAFC"),
        secondaryTextColor = Color.parseColor("#CCCBD5E1")
    ),
    AURORA_CYAN(
        id = "aurora_cyan",
        displayName = "Aurora Cyan",
        subtitle = "Refracción fría en tonos cian y violeta",
        fillTop = Color.argb(130, 95, 210, 255),
        fillBottom = Color.argb(85, 118, 92, 245),
        rimTopLeft = Color.argb(225, 220, 252, 255),
        rimBottomRight = Color.argb(145, 175, 140, 255),
        accentColor = Color.parseColor("#72F5B8"),
        primaryTextColor = Color.parseColor("#FFFFFFFF"),
        secondaryTextColor = Color.parseColor("#E0E6F7FF")
    ),
    SUNSET_ROSE(
        id = "sunset_rose",
        displayName = "Rosa Ámbar",
        subtitle = "Vidrio cálido tornasolado dorado y rosa",
        fillTop = Color.argb(130, 255, 168, 195),
        fillBottom = Color.argb(80, 255, 186, 112),
        rimTopLeft = Color.argb(225, 255, 240, 246),
        rimBottomRight = Color.argb(140, 255, 200, 135),
        accentColor = Color.parseColor("#FFD27D"),
        primaryTextColor = Color.parseColor("#FFFFFFFF"),
        secondaryTextColor = Color.parseColor("#E6FFF0F5")
    );

    companion object {
        fun fromId(id: String?): GlassStyle =
            entries.firstOrNull { it.id == id } ?: CRYSTAL_FROST
    }
}

enum class GlassDesignVariant(
    val id: String,
    val displayName: String,
    val description: String
) {
    FLOATING_CAPSULE(
        id = "floating_capsule",
        displayName = "Cápsulas Flotantes",
        description = "Módulos en píldoras translúcidas con reflejo fluido"
    ),
    BENTO_PRISM(
        id = "bento_prism",
        displayName = "Bento Prismático",
        description = "Rejilla de cristal dividida con destello en bordes"
    ),
    MINIMAL_CENTER(
        id = "minimal_center",
        displayName = "Centrado Minimal",
        description = "Simetría limpia enfocada en el centro del widget"
    );

    companion object {
        fun fromId(id: String?): GlassDesignVariant =
            entries.firstOrNull { it.id == id } ?: FLOATING_CAPSULE
    }
}

data class GlassConfig(
    val style: GlassStyle = GlassStyle.CRYSTAL_FROST,
    val designVariant: GlassDesignVariant = GlassDesignVariant.FLOATING_CAPSULE,
    val opacityPercent: Int = 75,
    val cornerRadiusDp: Int = 26,
    val specularIntensity: Int = 85,
    val use24HourClock: Boolean = true,
    val weatherCityLabel: String = "Ubicación actual",
    val demoHeadphonesEnabled: Boolean = false
)

object GlassPreferences {
    private const val PREFS_NAME = "liquid_glass_prefs"

    private const val KEY_STYLE = "glass_style"
    private const val KEY_DESIGN = "glass_design_variant"
    private const val KEY_OPACITY = "glass_opacity"
    private const val KEY_RADIUS = "glass_radius"
    private const val KEY_SPECULAR = "glass_specular"
    private const val KEY_24H = "clock_24h"
    private const val KEY_WEATHER_CITY = "weather_city"
    private const val KEY_DEMO_HEADPHONES = "demo_headphones"

    fun getConfig(context: Context): GlassConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return GlassConfig(
            style = GlassStyle.fromId(prefs.getString(KEY_STYLE, GlassStyle.CRYSTAL_FROST.id)),
            designVariant = GlassDesignVariant.fromId(
                prefs.getString(KEY_DESIGN, GlassDesignVariant.FLOATING_CAPSULE.id)
            ),
            opacityPercent = prefs.getInt(KEY_OPACITY, 75).coerceIn(25, 100),
            cornerRadiusDp = prefs.getInt(KEY_RADIUS, 26).coerceIn(12, 36),
            specularIntensity = prefs.getInt(KEY_SPECULAR, 85).coerceIn(20, 100),
            use24HourClock = prefs.getBoolean(KEY_24H, true),
            weatherCityLabel = prefs.getString(KEY_WEATHER_CITY, "Ubicación actual")
                ?: "Ubicación actual",
            demoHeadphonesEnabled = prefs.getBoolean(KEY_DEMO_HEADPHONES, false)
        )
    }

    fun updateStyle(context: Context, style: GlassStyle) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_STYLE, style.id)
        }
    }

    fun updateDesignVariant(context: Context, variant: GlassDesignVariant) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_DESIGN, variant.id)
        }
    }

    fun updateOpacity(context: Context, opacityPercent: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putInt(KEY_OPACITY, opacityPercent.coerceIn(25, 100))
        }
    }

    fun updateCornerRadius(context: Context, radiusDp: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putInt(KEY_RADIUS, radiusDp.coerceIn(12, 36))
        }
    }

    fun updateSpecular(context: Context, intensity: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putInt(KEY_SPECULAR, intensity.coerceIn(20, 100))
        }
    }

    fun updateUse24Hour(context: Context, use24Hour: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_24H, use24Hour)
        }
    }

    fun updateDemoHeadphones(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_DEMO_HEADPHONES, enabled)
        }
    }
}
