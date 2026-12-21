package com.liquidglass.widgets.theme

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import androidx.core.content.edit

enum class WidgetKind(
    val id: String,
    val title: String,
    val subtitle: String
) {
    DASHBOARD("dashboard", "Panel Todo en Uno", "Reloj, clima, agenda, audífonos y Spotify"),
    MEDIA("media", "Reproductor Spotify", "Fondo carátula, ícono centrado y accesos"),
    CLOCK("clock", "Reloj", "Fuentes, formato numérico, grosor y color"),
    WEATHER("weather", "Clima", "Localidad GPS, fuentes e íconos cristal"),
    CALENDAR("calendar", "Calendario", "Mes completo, feriados bancarios y agenda"),
    HEADPHONES("headphones", "Batería Audífonos", "Nivel Bluetooth en anillo o barra")
}

enum class HorizontalSlot(val id: String, val label: String) {
    LEFT("left", "Izquierda"),
    CENTER("center", "Centro"),
    RIGHT("right", "Derecha");

    companion object {
        fun fromId(id: String?): HorizontalSlot = entries.firstOrNull { it.id == id } ?: LEFT
    }
}

enum class VerticalSlot(val id: String, val label: String) {
    TOP("top", "Arriba"),
    CENTER("center", "Centro"),
    BOTTOM("bottom", "Abajo");

    companion object {
        fun fromId(id: String?): VerticalSlot = entries.firstOrNull { it.id == id } ?: TOP
    }
}

enum class GlassFontFamily(val id: String, val label: String) {
    MODERN_SANS("modern_sans", "Moderna Sans"),
    EDITORIAL_SERIF("editorial_serif", "Editorial Serif"),
    TECH_MONO("tech_mono", "Técnica Mono"),
    CONDENSED_DISPLAY("condensed", "Condensada");

    fun toTypeface(weightLevel: Int): Typeface {
        val base = when (this) {
            MODERN_SANS -> Typeface.SANS_SERIF
            EDITORIAL_SERIF -> Typeface.SERIF
            TECH_MONO -> Typeface.MONOSPACE
            CONDENSED_DISPLAY -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        }
        val weight = when (weightLevel.coerceIn(1, 5)) {
            1 -> 200
            2 -> 350
            3 -> 500
            4 -> 700
            else -> 900
        }
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            Typeface.create(base, weight, false)
        } else {
            if (weightLevel >= 4) Typeface.create(base, Typeface.BOLD) else base
        }
    }

    companion object {
        fun fromId(id: String?): GlassFontFamily =
            entries.firstOrNull { it.id == id } ?: MODERN_SANS
    }
}

enum class ClockNumberFormat(val id: String, val label: String) {
    STANDARD("standard", "Estándar (9:45)"),
    LEADING_ZERO("leading_zero", "Dos dígitos (09:45)"),
    DOT_SEPARATOR("dot_sep", "Con punto (09.45)"),
    STACKED("stacked", "Apilado (09 / 45)"),
    ROMAN("roman", "Romanos (IX:XLV)");

    companion object {
        fun fromId(id: String?): ClockNumberFormat =
            entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

enum class GlassColorSwatch(
    val id: String,
    val label: String,
    val colorInt: Int
) {
    WHITE("white", "Blanco", Color.WHITE),
    CYAN("cyan", "Cyan Neón", Color.parseColor("#7DE8FF")),
    SPOTIFY_GREEN("green", "Verde Menta", Color.parseColor("#72F5B8")),
    GOLD("gold", "Dorado", Color.parseColor("#FFD27D")),
    CORAL("coral", "Rosa Coral", Color.parseColor("#FF8A9E")),
    ELECTRIC_BLUE("blue", "Azul Eléctrico", Color.parseColor("#6EA8FF")),
    OBSIDIAN("obsidian", "Oscuro", Color.parseColor("#111827")),
    TRANSPARENT("transparent", "Sin Relleno", Color.TRANSPARENT);

    companion object {
        fun fromId(id: String?, fallback: GlassColorSwatch = WHITE): GlassColorSwatch =
            entries.firstOrNull { it.id == id } ?: fallback
    }
}

enum class ClockDisplayFormat(val id: String, val label: String) {
    DIGITAL_HERO("digital_hero", "Digital Grande"),
    DIGITAL_COMPACT("digital_compact", "Digital Compacto"),
    ANALOG_GLASS("analog_glass", "Analógico Cristal"),
    EDITORIAL_STACK("editorial_stack", "Editorial Pila");

    companion object {
        fun fromId(id: String?): ClockDisplayFormat =
            entries.firstOrNull { it.id == id } ?: DIGITAL_HERO
    }
}

enum class WeatherDisplayFormat(val id: String, val label: String) {
    DETAILED_CARD("detailed_card", "Tarjeta Completa"),
    HERO_CENTER("hero_center", "Temperatura Centrada"),
    CAPSULE_METRICS("capsule_metrics", "Cápsulas Métricas");

    companion object {
        fun fromId(id: String?): WeatherDisplayFormat =
            entries.firstOrNull { it.id == id } ?: DETAILED_CARD
    }
}

enum class WeatherIconPack(val id: String, val label: String) {
    GLASS_3D("glass_3d", "Cristal 3D"),
    MINIMAL_LINE("minimal_line", "Líneas Finas"),
    CLASSIC_SOFT("classic_soft", "Clásico Suave");

    companion object {
        fun fromId(id: String?): WeatherIconPack =
            entries.firstOrNull { it.id == id } ?: GLASS_3D
    }
}

enum class CalendarDisplayFormat(val id: String, val label: String) {
    MONTH_GRID("month_grid", "Mes Completo + Feriados"),
    SPLIT_BADGE("split_badge", "Cápsula + Lista"),
    TIMELINE_ONLY("timeline_only", "Solo Lista Limpia"),
    NEXT_FOCUS("next_focus", "Próximo Evento");

    companion object {
        fun fromId(id: String?): CalendarDisplayFormat =
            entries.firstOrNull { it.id == id } ?: MONTH_GRID
    }
}

enum class MediaDisplayFormat(val id: String, val label: String) {
    FULL_ART_FRAME("full_art_frame", "Fondo Carátula + Controles"),
    CENTERED_ORB("centered_orb", "Ícono Centrado"),
    LEFT_COVER("left_cover", "Carátula Izquierda"),
    RIGHT_COVER("right_cover", "Carátula Derecha"),
    MINIMAL_BAR("minimal_bar", "Controles Limpios");

    companion object {
        fun fromId(id: String?): MediaDisplayFormat =
            entries.firstOrNull { it.id == id } ?: FULL_ART_FRAME
    }
}

enum class HeadphonesDisplayFormat(val id: String, val label: String) {
    RING_SPLIT("ring_split", "Anillo + Detalle"),
    RING_CENTERED("ring_centered", "Anillo Centrado"),
    LIQUID_BAR("liquid_bar", "Barra Líquida");

    companion object {
        fun fromId(id: String?): HeadphonesDisplayFormat =
            entries.firstOrNull { it.id == id } ?: RING_SPLIT
    }
}

enum class DashboardDisplayFormat(val id: String, val label: String) {
    MEDIA_CENTER_HERO("media_center_hero", "Spotify Centrado"),
    TOP_HEADER_COMPACT("top_header_compact", "Cabecera + Fila"),
    MEDIA_TOP_BENTO("media_top_bento", "Spotify Arriba");

    companion object {
        fun fromId(id: String?): DashboardDisplayFormat =
            entries.firstOrNull { it.id == id } ?: MEDIA_CENTER_HERO
    }
}

data class WidgetCustomConfig(
    // Independent visual overrides (when useCustomAppearance == true)
    val useCustomAppearance: Boolean = false,
    val style: GlassStyle = GlassStyle.CRYSTAL_FROST,
    val designVariant: GlassDesignVariant = GlassDesignVariant.FLOATING_CAPSULE,
    val opacityPercent: Int = 75,
    val specularIntensity: Int = 85,
    val cornerRadiusDp: Int = 26,
    val contentScalePercent: Int = 115, // 75% .. 150% independent content scale

    // Clock options
    val clockFormat: ClockDisplayFormat = ClockDisplayFormat.DIGITAL_HERO,
    val clockAlignment: HorizontalSlot = HorizontalSlot.LEFT,
    val clockMetaPosition: VerticalSlot = VerticalSlot.TOP,
    val clockFont: GlassFontFamily = GlassFontFamily.MODERN_SANS,
    val clockNumberFormat: ClockNumberFormat = ClockNumberFormat.STANDARD,
    val clockWeightLevel: Int = 2, // 1 (extra-delgado) .. 5 (grueso)
    val clockOutlineWidthDp: Float = 1.6f, // 0f .. 5f
    val clockFillColor: GlassColorSwatch = GlassColorSwatch.WHITE,
    val clockOutlineColor: GlassColorSwatch = GlassColorSwatch.CYAN,
    val clockShowDate: Boolean = true,
    val clockShowSeconds: Boolean = true,
    val clockShowAlarm: Boolean = true,
    val clockUse24h: Boolean = true,

    // Weather options
    val weatherFormat: WeatherDisplayFormat = WeatherDisplayFormat.DETAILED_CARD,
    val weatherIconPosition: HorizontalSlot = HorizontalSlot.RIGHT,
    val weatherFont: GlassFontFamily = GlassFontFamily.MODERN_SANS,
    val weatherIconPack: WeatherIconPack = WeatherIconPack.GLASS_3D,
    val weatherShowCity: Boolean = true,
    val weatherShowLocality: Boolean = true,
    val weatherShowCondition: Boolean = true,
    val weatherShowHighLow: Boolean = true,
    val weatherShowHumidityWind: Boolean = true,
    val weatherShowIcon: Boolean = true,
    val weatherShowRefresh: Boolean = true,

    // Calendar options
    val calendarFormat: CalendarDisplayFormat = CalendarDisplayFormat.MONTH_GRID,
    val calendarBadgePosition: HorizontalSlot = HorizontalSlot.LEFT,
    val calendarMaxEvents: Int = 3,
    val calendarShowDateBadge: Boolean = true,
    val calendarShowEventTime: Boolean = true,
    val calendarShowHolidays: Boolean = true,
    val calendarShowRefresh: Boolean = true,

    // Media / Spotify options
    val mediaFormat: MediaDisplayFormat = MediaDisplayFormat.FULL_ART_FRAME,
    val mediaShowAlbumArt: Boolean = true,
    val mediaShowSourceBadge: Boolean = true,
    val mediaShowArtist: Boolean = true,
    val mediaShowProgress: Boolean = true,
    val mediaShowSpotifyShortcuts: Boolean = true,
    val mediaShowSeekButtons: Boolean = true,

    // Headphones options
    val headphonesFormat: HeadphonesDisplayFormat = HeadphonesDisplayFormat.RING_SPLIT,
    val headphonesRingPosition: HorizontalSlot = HorizontalSlot.LEFT,
    val headphonesShowPercent: Boolean = true,
    val headphonesShowName: Boolean = true,
    val headphonesShowStatus: Boolean = true,
    val headphonesShowBadge: Boolean = true,
    val headphonesShowRefresh: Boolean = true,

    // Dashboard options
    val dashboardFormat: DashboardDisplayFormat = DashboardDisplayFormat.MEDIA_CENTER_HERO,
    val dashboardShowClock: Boolean = true,
    val dashboardShowWeather: Boolean = true,
    val dashboardShowHeadphones: Boolean = true,
    val dashboardShowCalendar: Boolean = true,
    val dashboardShowMedia: Boolean = true,
    val dashboardShowSpotifyShortcuts: Boolean = true,
    val dashboardShowProgress: Boolean = true
)

object WidgetConfigStore {
    private const val PREFS_NAME = "liquid_glass_widget_configs"

    fun get(context: Context, kind: WidgetKind): WidgetCustomConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = "${kind.id}_"
        val global = GlassPreferences.getConfig(context)

        return WidgetCustomConfig(
            useCustomAppearance = prefs.getBoolean("${p}custom_app", false),
            style = GlassStyle.fromId(prefs.getString("${p}style", global.style.id)),
            designVariant = GlassDesignVariant.fromId(
                prefs.getString("${p}design", global.designVariant.id)
            ),
            opacityPercent = prefs.getInt("${p}opacity", global.opacityPercent).coerceIn(25, 100),
            specularIntensity = prefs.getInt("${p}specular", global.specularIntensity).coerceIn(20, 100),
            cornerRadiusDp = prefs.getInt("${p}radius", global.cornerRadiusDp).coerceIn(12, 36),
            contentScalePercent = prefs.getInt("${p}scale_pct", 115).coerceIn(75, 150),

            clockFormat = ClockDisplayFormat.fromId(prefs.getString("${p}clk_fmt", null)),
            clockAlignment = HorizontalSlot.fromId(prefs.getString("${p}clk_align", HorizontalSlot.LEFT.id)),
            clockMetaPosition = VerticalSlot.fromId(prefs.getString("${p}clk_meta_pos", VerticalSlot.TOP.id)),
            clockFont = GlassFontFamily.fromId(prefs.getString("${p}clk_font", null)),
            clockNumberFormat = ClockNumberFormat.fromId(prefs.getString("${p}clk_num_fmt", null)),
            clockWeightLevel = prefs.getInt("${p}clk_weight", 2).coerceIn(1, 5),
            clockOutlineWidthDp = prefs.getFloat("${p}clk_outline_w", 1.6f).coerceIn(0f, 5f),
            clockFillColor = GlassColorSwatch.fromId(prefs.getString("${p}clk_fill_c", null), GlassColorSwatch.WHITE),
            clockOutlineColor = GlassColorSwatch.fromId(prefs.getString("${p}clk_line_c", null), GlassColorSwatch.CYAN),
            clockShowDate = prefs.getBoolean("${p}clk_date", true),
            clockShowSeconds = prefs.getBoolean("${p}clk_sec", true),
            clockShowAlarm = prefs.getBoolean("${p}clk_alarm", true),
            clockUse24h = prefs.getBoolean("${p}clk_24h", global.use24HourClock),

            weatherFormat = WeatherDisplayFormat.fromId(prefs.getString("${p}wth_fmt", null)),
            weatherIconPosition = HorizontalSlot.fromId(prefs.getString("${p}wth_icon_pos", HorizontalSlot.RIGHT.id)),
            weatherFont = GlassFontFamily.fromId(prefs.getString("${p}wth_font", null)),
            weatherIconPack = WeatherIconPack.fromId(prefs.getString("${p}wth_pack", null)),
            weatherShowCity = prefs.getBoolean("${p}wth_city", true),
            weatherShowLocality = prefs.getBoolean("${p}wth_loc", true),
            weatherShowCondition = prefs.getBoolean("${p}wth_cond", true),
            weatherShowHighLow = prefs.getBoolean("${p}wth_hl", true),
            weatherShowHumidityWind = prefs.getBoolean("${p}wth_hum", true),
            weatherShowIcon = prefs.getBoolean("${p}wth_icon", true),
            weatherShowRefresh = prefs.getBoolean("${p}wth_ref", true),

            calendarFormat = CalendarDisplayFormat.fromId(prefs.getString("${p}cal_fmt", null)),
            calendarBadgePosition = HorizontalSlot.fromId(prefs.getString("${p}cal_badge_pos", HorizontalSlot.LEFT.id)),
            calendarMaxEvents = prefs.getInt("${p}cal_max", 3).coerceIn(1, 3),
            calendarShowDateBadge = prefs.getBoolean("${p}cal_badge", true),
            calendarShowEventTime = prefs.getBoolean("${p}cal_time", true),
            calendarShowHolidays = prefs.getBoolean("${p}cal_hol", true),
            calendarShowRefresh = prefs.getBoolean("${p}cal_ref", true),

            mediaFormat = MediaDisplayFormat.fromId(prefs.getString("${p}med_fmt", null)),
            mediaShowAlbumArt = prefs.getBoolean("${p}med_art", true),
            mediaShowSourceBadge = prefs.getBoolean("${p}med_src", true),
            mediaShowArtist = prefs.getBoolean("${p}med_artist", true),
            mediaShowProgress = prefs.getBoolean("${p}med_prog", true),
            mediaShowSpotifyShortcuts = prefs.getBoolean("${p}med_spot", true),
            mediaShowSeekButtons = prefs.getBoolean("${p}med_seek", true),

            headphonesFormat = HeadphonesDisplayFormat.fromId(prefs.getString("${p}hp_fmt", null)),
            headphonesRingPosition = HorizontalSlot.fromId(prefs.getString("${p}hp_pos", HorizontalSlot.LEFT.id)),
            headphonesShowPercent = prefs.getBoolean("${p}hp_pct", true),
            headphonesShowName = prefs.getBoolean("${p}hp_name", true),
            headphonesShowStatus = prefs.getBoolean("${p}hp_status", true),
            headphonesShowBadge = prefs.getBoolean("${p}hp_badge", true),
            headphonesShowRefresh = prefs.getBoolean("${p}hp_ref", true),

            dashboardFormat = DashboardDisplayFormat.fromId(prefs.getString("${p}dash_fmt", null)),
            dashboardShowClock = prefs.getBoolean("${p}dash_clk", true),
            dashboardShowWeather = prefs.getBoolean("${p}dash_wth", true),
            dashboardShowHeadphones = prefs.getBoolean("${p}dash_hp", true),
            dashboardShowCalendar = prefs.getBoolean("${p}dash_cal", true),
            dashboardShowMedia = prefs.getBoolean("${p}dash_med", true),
            dashboardShowSpotifyShortcuts = prefs.getBoolean("${p}dash_spot", true),
            dashboardShowProgress = prefs.getBoolean("${p}dash_prog", true)
        )
    }

    fun save(context: Context, kind: WidgetKind, cfg: WidgetCustomConfig) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = "${kind.id}_"
        prefs.edit {
            putBoolean("${p}custom_app", cfg.useCustomAppearance)
            putString("${p}style", cfg.style.id)
            putString("${p}design", cfg.designVariant.id)
            putInt("${p}opacity", cfg.opacityPercent.coerceIn(25, 100))
            putInt("${p}specular", cfg.specularIntensity.coerceIn(20, 100))
            putInt("${p}radius", cfg.cornerRadiusDp.coerceIn(12, 36))
            putInt("${p}scale_pct", cfg.contentScalePercent.coerceIn(75, 150))

            putString("${p}clk_fmt", cfg.clockFormat.id)
            putString("${p}clk_align", cfg.clockAlignment.id)
            putString("${p}clk_meta_pos", cfg.clockMetaPosition.id)
            putString("${p}clk_font", cfg.clockFont.id)
            putString("${p}clk_num_fmt", cfg.clockNumberFormat.id)
            putInt("${p}clk_weight", cfg.clockWeightLevel.coerceIn(1, 5))
            putFloat("${p}clk_outline_w", cfg.clockOutlineWidthDp.coerceIn(0f, 5f))
            putString("${p}clk_fill_c", cfg.clockFillColor.id)
            putString("${p}clk_line_c", cfg.clockOutlineColor.id)
            putBoolean("${p}clk_date", cfg.clockShowDate)
            putBoolean("${p}clk_sec", cfg.clockShowSeconds)
            putBoolean("${p}clk_alarm", cfg.clockShowAlarm)
            putBoolean("${p}clk_24h", cfg.clockUse24h)

            putString("${p}wth_fmt", cfg.weatherFormat.id)
            putString("${p}wth_icon_pos", cfg.weatherIconPosition.id)
            putString("${p}wth_font", cfg.weatherFont.id)
            putString("${p}wth_pack", cfg.weatherIconPack.id)
            putBoolean("${p}wth_city", cfg.weatherShowCity)
            putBoolean("${p}wth_loc", cfg.weatherShowLocality)
            putBoolean("${p}wth_cond", cfg.weatherShowCondition)
            putBoolean("${p}wth_hl", cfg.weatherShowHighLow)
            putBoolean("${p}wth_hum", cfg.weatherShowHumidityWind)
            putBoolean("${p}wth_icon", cfg.weatherShowIcon)
            putBoolean("${p}wth_ref", cfg.weatherShowRefresh)

            putString("${p}cal_fmt", cfg.calendarFormat.id)
            putString("${p}cal_badge_pos", cfg.calendarBadgePosition.id)
            putInt("${p}cal_max", cfg.calendarMaxEvents.coerceIn(1, 3))
            putBoolean("${p}cal_badge", cfg.calendarShowDateBadge)
            putBoolean("${p}cal_time", cfg.calendarShowEventTime)
            putBoolean("${p}cal_hol", cfg.calendarShowHolidays)
            putBoolean("${p}cal_ref", cfg.calendarShowRefresh)

            putString("${p}med_fmt", cfg.mediaFormat.id)
            putBoolean("${p}med_art", cfg.mediaShowAlbumArt)
            putBoolean("${p}med_src", cfg.mediaShowSourceBadge)
            putBoolean("${p}med_artist", cfg.mediaShowArtist)
            putBoolean("${p}med_prog", cfg.mediaShowProgress)
            putBoolean("${p}med_spot", cfg.mediaShowSpotifyShortcuts)
            putBoolean("${p}med_seek", cfg.mediaShowSeekButtons)

            putString("${p}hp_fmt", cfg.headphonesFormat.id)
            putString("${p}hp_pos", cfg.headphonesRingPosition.id)
            putBoolean("${p}hp_pct", cfg.headphonesShowPercent)
            putBoolean("${p}hp_name", cfg.headphonesShowName)
            putBoolean("${p}hp_status", cfg.headphonesShowStatus)
            putBoolean("${p}hp_badge", cfg.headphonesShowBadge)
            putBoolean("${p}hp_ref", cfg.headphonesShowRefresh)

            putString("${p}dash_fmt", cfg.dashboardFormat.id)
            putBoolean("${p}dash_clk", cfg.dashboardShowClock)
            putBoolean("${p}dash_wth", cfg.dashboardShowWeather)
            putBoolean("${p}dash_hp", cfg.dashboardShowHeadphones)
            putBoolean("${p}dash_cal", cfg.dashboardShowCalendar)
            putBoolean("${p}dash_med", cfg.dashboardShowMedia)
            putBoolean("${p}dash_spot", cfg.dashboardShowSpotifyShortcuts)
            putBoolean("${p}dash_prog", cfg.dashboardShowProgress)
        }
    }

    fun reset(context: Context, kind: WidgetKind) {
        val global = GlassPreferences.getConfig(context)
        save(
            context,
            kind,
            WidgetCustomConfig(
                style = global.style,
                designVariant = global.designVariant,
                opacityPercent = global.opacityPercent,
                specularIntensity = global.specularIntensity,
                cornerRadiusDp = global.cornerRadiusDp,
                clockUse24h = global.use24HourClock
            )
        )
    }

    fun resolveGlassConfig(context: Context, kind: WidgetKind): Pair<GlassConfig, WidgetCustomConfig> {
        val global = GlassPreferences.getConfig(context)
        val widgetCfg = get(context, kind)
        val effectiveGlass = if (widgetCfg.useCustomAppearance) {
            global.copy(
                style = widgetCfg.style,
                designVariant = widgetCfg.designVariant,
                opacityPercent = widgetCfg.opacityPercent,
                specularIntensity = widgetCfg.specularIntensity,
                cornerRadiusDp = widgetCfg.cornerRadiusDp
            )
        } else {
            global
        }
        return effectiveGlass to widgetCfg
    }
}
