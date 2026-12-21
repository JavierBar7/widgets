package com.liquidglass.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.liquidglass.widgets.bluetooth.HeadphonesStatus
import com.liquidglass.widgets.calendar.CalendarRepository
import com.liquidglass.widgets.calendar.CalendarSnapshot
import com.liquidglass.widgets.media.MediaSnapshot
import com.liquidglass.widgets.theme.CalendarDisplayFormat
import com.liquidglass.widgets.theme.ClockDisplayFormat
import com.liquidglass.widgets.theme.ClockNumberFormat
import com.liquidglass.widgets.theme.DashboardDisplayFormat
import com.liquidglass.widgets.theme.GlassColorSwatch
import com.liquidglass.widgets.theme.GlassConfig
import com.liquidglass.widgets.theme.GlassDesignVariant
import com.liquidglass.widgets.theme.GlassFontFamily
import com.liquidglass.widgets.theme.GlassPreferences
import com.liquidglass.widgets.theme.GlassStyle
import com.liquidglass.widgets.theme.HeadphonesDisplayFormat
import com.liquidglass.widgets.theme.HorizontalSlot
import com.liquidglass.widgets.theme.LiquidGlassRenderer
import com.liquidglass.widgets.theme.MediaDisplayFormat
import com.liquidglass.widgets.theme.VerticalSlot
import com.liquidglass.widgets.theme.WeatherDisplayFormat
import com.liquidglass.widgets.theme.WeatherIconPack
import com.liquidglass.widgets.theme.WidgetConfigStore
import com.liquidglass.widgets.theme.WidgetCustomConfig
import com.liquidglass.widgets.theme.WidgetKind
import com.liquidglass.widgets.weather.WeatherData
import kotlin.math.roundToInt

@Composable
fun WidgetEditorDialog(
    kind: WidgetKind,
    weatherData: WeatherData,
    btStatus: HeadphonesStatus,
    mediaSnapshot: MediaSnapshot,
    calSnapshot: CalendarSnapshot,
    onConfigSaved: () -> Unit,
    onPinWidget: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var custom by remember(kind) { mutableStateOf(WidgetConfigStore.get(context, kind)) }
    var activeTab by remember { mutableIntStateOf(0) }

    val globalGlass = GlassPreferences.getConfig(context)
    val effectiveGlass = if (custom.useCustomAppearance) {
        globalGlass.copy(
            style = custom.style,
            designVariant = custom.designVariant,
            opacityPercent = custom.opacityPercent,
            specularIntensity = custom.specularIntensity,
            cornerRadiusDp = custom.cornerRadiusDp
        )
    } else {
        globalGlass
    }

    fun applyChange(updated: WidgetCustomConfig) {
        custom = updated
        WidgetConfigStore.save(context, kind, updated)
        onConfigSaved()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0E1B33), Color(0xFF070C17))
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Editar • ${kind.title}",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = kind.subtitle,
                            color = Color(0xFF9EC3EC),
                            fontSize = 12.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = Color.White)
                    }
                }

                LiveWidgetPreviewBox(
                    kind = kind,
                    glass = effectiveGlass,
                    custom = custom,
                    weatherData = weatherData,
                    btStatus = btStatus,
                    mediaSnapshot = mediaSnapshot,
                    calSnapshot = calSnapshot
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Diseño y Fuente", "Qué mostrar", "Cristal propio").forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) Color(0xFF7DE8FF).copy(alpha = 0.25f)
                                    else Color.Transparent
                                )
                                .clickable { activeTab = idx }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color(0xFF7DE8FF) else Color.White.copy(alpha = 0.78f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        0 -> LayoutAndFormatTab(kind, custom, ::applyChange)
                        1 -> VisibilityTogglesTab(kind, custom, ::applyChange)
                        else -> IndependentGlassTab(custom, ::applyChange)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            WidgetConfigStore.reset(context, kind)
                            custom = WidgetConfigStore.get(context, kind)
                            onConfigSaved()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restablecer", fontSize = 12.sp)
                    }
                    Button(
                        onClick = onPinWidget,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF7DE8FF),
                            contentColor = Color(0xFF06101E)
                        )
                    ) {
                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Fijar widget", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LayoutAndFormatTab(
    kind: WidgetKind,
    custom: WidgetCustomConfig,
    onChange: (WidgetCustomConfig) -> Unit
) {
    EditorSlider(
        label = "Tamaño del contenido: ${custom.contentScalePercent}%",
        value = custom.contentScalePercent.toFloat(),
        range = 75f..150f
    ) {
        onChange(custom.copy(contentScalePercent = it.roundToInt().coerceIn(75, 150)))
    }
    when (kind) {
        WidgetKind.CLOCK -> {
            OptionChipGroup(
                title = "Estilo del reloj",
                options = ClockDisplayFormat.entries.map { it to it.label },
                selected = custom.clockFormat,
                onSelect = { onChange(custom.copy(clockFormat = it)) }
            )
            OptionChipGroup(
                title = "Fuente tipográfica",
                options = GlassFontFamily.entries.map { it to it.label },
                selected = custom.clockFont,
                onSelect = { onChange(custom.copy(clockFont = it)) }
            )
            OptionChipGroup(
                title = "Formato de los números",
                options = ClockNumberFormat.entries.map { it to it.label },
                selected = custom.clockNumberFormat,
                onSelect = { onChange(custom.copy(clockNumberFormat = it)) }
            )
            EditorSlider(
                label = "Grosor del trazo (delgado ↔ grueso): Nivel ${custom.clockWeightLevel}/5",
                value = custom.clockWeightLevel.toFloat(),
                range = 1f..5f
            ) {
                onChange(custom.copy(clockWeightLevel = it.roundToInt().coerceIn(1, 5)))
            }
            EditorSlider(
                label = "Grosor de línea/contorno: ${String.format("%.1f", custom.clockOutlineWidthDp)} dp",
                value = custom.clockOutlineWidthDp,
                range = 0f..5f
            ) {
                onChange(custom.copy(clockOutlineWidthDp = it))
            }
            ColorSwatchGroup(
                title = "Color de relleno de los números",
                selected = custom.clockFillColor,
                onSelect = { onChange(custom.copy(clockFillColor = it)) }
            )
            ColorSwatchGroup(
                title = "Color de línea / contorno",
                selected = custom.clockOutlineColor,
                onSelect = { onChange(custom.copy(clockOutlineColor = it)) }
            )
            OptionChipGroup(
                title = "Alineación del reloj",
                options = HorizontalSlot.entries.map { it to it.label },
                selected = custom.clockAlignment,
                onSelect = { onChange(custom.copy(clockAlignment = it)) }
            )
            OptionChipGroup(
                title = "Posición de fecha y alarma",
                options = listOf(VerticalSlot.TOP to "Arriba", VerticalSlot.BOTTOM to "Abajo"),
                selected = custom.clockMetaPosition,
                onSelect = { onChange(custom.copy(clockMetaPosition = it)) }
            )
        }

        WidgetKind.WEATHER -> {
            OptionChipGroup(
                title = "Forma de mostrar el clima",
                options = WeatherDisplayFormat.entries.map { it to it.label },
                selected = custom.weatherFormat,
                onSelect = { onChange(custom.copy(weatherFormat = it)) }
            )
            OptionChipGroup(
                title = "Fuente de la temperatura",
                options = GlassFontFamily.entries.map { it to it.label },
                selected = custom.weatherFont,
                onSelect = { onChange(custom.copy(weatherFont = it)) }
            )
            OptionChipGroup(
                title = "Pack de imágenes del clima",
                options = WeatherIconPack.entries.map { it to it.label },
                selected = custom.weatherIconPack,
                onSelect = { onChange(custom.copy(weatherIconPack = it)) }
            )
            OptionChipGroup(
                title = "Posición de la imagen del clima",
                options = listOf(
                    HorizontalSlot.LEFT to "Izquierda",
                    HorizontalSlot.CENTER to "Arriba Centro",
                    HorizontalSlot.RIGHT to "Derecha"
                ),
                selected = custom.weatherIconPosition,
                onSelect = { onChange(custom.copy(weatherIconPosition = it)) }
            )
        }

        WidgetKind.CALENDAR -> {
            OptionChipGroup(
                title = "Modo de visualización",
                options = CalendarDisplayFormat.entries.map { it to it.label },
                selected = custom.calendarFormat,
                onSelect = { onChange(custom.copy(calendarFormat = it)) }
            )
            if (custom.calendarFormat != CalendarDisplayFormat.MONTH_GRID) {
                OptionChipGroup(
                    title = "Posición de la cápsula del día",
                    options = listOf(HorizontalSlot.LEFT to "Izquierda", HorizontalSlot.RIGHT to "Derecha"),
                    selected = custom.calendarBadgePosition,
                    onSelect = { onChange(custom.copy(calendarBadgePosition = it)) }
                )
                OptionChipGroup(
                    title = "Cantidad máxima de eventos",
                    options = listOf(1 to "1 evento", 2 to "2 eventos", 3 to "3 eventos"),
                    selected = custom.calendarMaxEvents,
                    onSelect = { onChange(custom.copy(calendarMaxEvents = it)) }
                )
            } else {
                Text(
                    text = "En 'Mes Completo' se muestran todos los días del mes con marcadores de eventos (Cyan) y feriados/bancarios (Ámbar). La lista de eventos aparece automáticamente si amplías el widget a más de 2x2.",
                    color = Color(0xFF9EC3EC),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }

        WidgetKind.MEDIA -> {
            OptionChipGroup(
                title = "Diseño del reproductor",
                options = MediaDisplayFormat.entries.map { it to it.label },
                selected = custom.mediaFormat,
                onSelect = { onChange(custom.copy(mediaFormat = it)) }
            )
        }

        WidgetKind.HEADPHONES -> {
            OptionChipGroup(
                title = "Forma de mostrar la batería",
                options = HeadphonesDisplayFormat.entries.map { it to it.label },
                selected = custom.headphonesFormat,
                onSelect = { onChange(custom.copy(headphonesFormat = it)) }
            )
            OptionChipGroup(
                title = "Posición del indicador",
                options = HorizontalSlot.entries.map { it to it.label },
                selected = custom.headphonesRingPosition,
                onSelect = { onChange(custom.copy(headphonesRingPosition = it)) }
            )
        }

        WidgetKind.DASHBOARD -> {
            OptionChipGroup(
                title = "Distribución del Panel Todo en Uno",
                options = DashboardDisplayFormat.entries.map { it to it.label },
                selected = custom.dashboardFormat,
                onSelect = { onChange(custom.copy(dashboardFormat = it)) }
            )
        }
    }
}

@Composable
private fun VisibilityTogglesTab(
    kind: WidgetKind,
    custom: WidgetCustomConfig,
    onChange: (WidgetCustomConfig) -> Unit
) {
    when (kind) {
        WidgetKind.CLOCK -> {
            EditorSwitch("Mostrar fecha", custom.clockShowDate) { onChange(custom.copy(clockShowDate = it)) }
            EditorSwitch("Mostrar próxima alarma", custom.clockShowAlarm) { onChange(custom.copy(clockShowAlarm = it)) }
            EditorSwitch("Mostrar segundos / AM-PM", custom.clockShowSeconds) { onChange(custom.copy(clockShowSeconds = it)) }
            EditorSwitch("Usar formato 24 horas", custom.clockUse24h) { onChange(custom.copy(clockUse24h = it)) }
        }

        WidgetKind.WEATHER -> {
            EditorSwitch("Mostrar nombre de ciudad", custom.weatherShowCity) { onChange(custom.copy(weatherShowCity = it)) }
            EditorSwitch("Mostrar localidad / barrio GPS", custom.weatherShowLocality) { onChange(custom.copy(weatherShowLocality = it)) }
            EditorSwitch("Mostrar imagen del clima", custom.weatherShowIcon) { onChange(custom.copy(weatherShowIcon = it)) }
            EditorSwitch("Mostrar descripción (Ej. Despejado)", custom.weatherShowCondition) { onChange(custom.copy(weatherShowCondition = it)) }
            EditorSwitch("Mostrar Máxima y Mínima", custom.weatherShowHighLow) { onChange(custom.copy(weatherShowHighLow = it)) }
            EditorSwitch("Mostrar humedad y viento", custom.weatherShowHumidityWind) { onChange(custom.copy(weatherShowHumidityWind = it)) }
            EditorSwitch("Mostrar botón actualizar (↻)", custom.weatherShowRefresh) { onChange(custom.copy(weatherShowRefresh = it)) }
        }

        WidgetKind.CALENDAR -> {
            EditorSwitch("Marcar feriados y bancarios del mes", custom.calendarShowHolidays) { onChange(custom.copy(calendarShowHolidays = it)) }
            EditorSwitch("Mostrar cápsula del día (modo lista)", custom.calendarShowDateBadge) { onChange(custom.copy(calendarShowDateBadge = it)) }
            EditorSwitch("Mostrar hora y día de cada evento", custom.calendarShowEventTime) { onChange(custom.copy(calendarShowEventTime = it)) }
            EditorSwitch("Mostrar botón actualizar (↻)", custom.calendarShowRefresh) { onChange(custom.copy(calendarShowRefresh = it)) }
        }

        WidgetKind.MEDIA -> {
            EditorSwitch("Mostrar imagen de la canción (Fondo / Carátula)", custom.mediaShowAlbumArt) { onChange(custom.copy(mediaShowAlbumArt = it)) }
            EditorSwitch("Mostrar insignia Spotify / App", custom.mediaShowSourceBadge) { onChange(custom.copy(mediaShowSourceBadge = it)) }
            EditorSwitch("Mostrar nombre del artista", custom.mediaShowArtist) { onChange(custom.copy(mediaShowArtist = it)) }
            EditorSwitch("Mostrar barra de progreso", custom.mediaShowProgress) { onChange(custom.copy(mediaShowProgress = it)) }
            EditorSwitch("Mostrar accesos Spotify (♥, 🔀, 🔁, 🔍, 📚)", custom.mediaShowSpotifyShortcuts) { onChange(custom.copy(mediaShowSpotifyShortcuts = it)) }
            EditorSwitch("Mostrar botones -15s / +15s", custom.mediaShowSeekButtons) { onChange(custom.copy(mediaShowSeekButtons = it)) }
        }

        WidgetKind.HEADPHONES -> {
            EditorSwitch("Mostrar porcentaje numérico", custom.headphonesShowPercent) { onChange(custom.copy(headphonesShowPercent = it)) }
            EditorSwitch("Mostrar nombre de audífonos", custom.headphonesShowName) { onChange(custom.copy(headphonesShowName = it)) }
            EditorSwitch("Mostrar estado de conexión", custom.headphonesShowStatus) { onChange(custom.copy(headphonesShowStatus = it)) }
            EditorSwitch("Mostrar insignia ACTIVO / DEMO", custom.headphonesShowBadge) { onChange(custom.copy(headphonesShowBadge = it)) }
            EditorSwitch("Mostrar botón actualizar (↻)", custom.headphonesShowRefresh) { onChange(custom.copy(headphonesShowRefresh = it)) }
        }

        WidgetKind.DASHBOARD -> {
            EditorSwitch("Mostrar Reloj y fecha", custom.dashboardShowClock) { onChange(custom.copy(dashboardShowClock = it)) }
            EditorSwitch("Mostrar Clima", custom.dashboardShowWeather) { onChange(custom.copy(dashboardShowWeather = it)) }
            EditorSwitch("Mostrar Batería de Audífonos", custom.dashboardShowHeadphones) { onChange(custom.copy(dashboardShowHeadphones = it)) }
            EditorSwitch("Mostrar Próximos eventos (Calendario)", custom.dashboardShowCalendar) { onChange(custom.copy(dashboardShowCalendar = it)) }
            EditorSwitch("Mostrar Reproductor Spotify", custom.dashboardShowMedia) { onChange(custom.copy(dashboardShowMedia = it)) }
            EditorSwitch("Mostrar accesos rápidos Spotify", custom.dashboardShowSpotifyShortcuts) { onChange(custom.copy(dashboardShowSpotifyShortcuts = it)) }
            EditorSwitch("Mostrar barra de progreso canción", custom.dashboardShowProgress) { onChange(custom.copy(dashboardShowProgress = it)) }
        }
    }
}

@Composable
private fun IndependentGlassTab(
    custom: WidgetCustomConfig,
    onChange: (WidgetCustomConfig) -> Unit
) {
    EditorSwitch(
        title = "Usar estilo Liquid Glass independiente para este widget",
        checked = custom.useCustomAppearance
    ) {
        onChange(custom.copy(useCustomAppearance = it))
    }

    if (!custom.useCustomAppearance) {
        Text(
            text = "Actualmente este widget hereda el tema global de la pantalla principal. Activa el interruptor para personalizar su color, opacidad, diseño y brillo por separado.",
            color = Color(0xFF9EB4D4),
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
        return
    }

    OptionChipGroup(
        title = "Acabado de color",
        options = GlassStyle.entries.map { it to it.displayName },
        selected = custom.style,
        onSelect = { onChange(custom.copy(style = it)) }
    )

    OptionChipGroup(
        title = "Diseño de refracción",
        options = GlassDesignVariant.entries.map { it to it.displayName },
        selected = custom.designVariant,
        onSelect = { onChange(custom.copy(designVariant = it)) }
    )

    EditorSlider("Opacidad propia: ${custom.opacityPercent}%", custom.opacityPercent.toFloat(), 25f..100f) {
        onChange(custom.copy(opacityPercent = it.toInt()))
    }
    EditorSlider("Brillo especular propio: ${custom.specularIntensity}%", custom.specularIntensity.toFloat(), 20f..100f) {
        onChange(custom.copy(specularIntensity = it.toInt()))
    }
    EditorSlider("Curvatura propia: ${custom.cornerRadiusDp} dp", custom.cornerRadiusDp.toFloat(), 12f..36f) {
        onChange(custom.copy(cornerRadiusDp = it.toInt()))
    }
}

@Composable
private fun LiveWidgetPreviewBox(
    kind: WidgetKind,
    glass: GlassConfig,
    custom: WidgetCustomConfig,
    weatherData: WeatherData,
    btStatus: HeadphonesStatus,
    mediaSnapshot: MediaSnapshot,
    calSnapshot: CalendarSnapshot
) {
    val context = LocalContext.current
    val previewHeight = when (kind) {
        WidgetKind.DASHBOARD -> 176.dp
        WidgetKind.CALENDAR -> if (custom.calendarFormat == CalendarDisplayFormat.MONTH_GRID) 200.dp else 136.dp
        else -> 144.dp
    }
    val cScale = (custom.contentScalePercent / 100f).coerceIn(0.75f, 1.50f)

    val isFullArtMedia = kind == WidgetKind.MEDIA && custom.mediaFormat == MediaDisplayFormat.FULL_ART_FRAME
    val glassBg = remember(
        glass,
        previewHeight,
        isFullArtMedia,
        mediaSnapshot.albumArt,
        mediaSnapshot.isPlaying,
        custom.mediaShowAlbumArt
    ) {
        if (isFullArtMedia) {
            LiquidGlassRenderer.renderAlbumArtGlassBackground(
                context = context,
                widthDp = 330f,
                heightDp = previewHeight.value,
                albumArt = if (custom.mediaShowAlbumArt) mediaSnapshot.albumArt else null,
                isPlaying = mediaSnapshot.isPlaying,
                isSpotify = mediaSnapshot.isSpotify,
                config = glass
            ).asImageBitmap()
        } else {
            LiquidGlassRenderer.renderGlassPanel(context, 330f, previewHeight.value, glass).asImageBitmap()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(previewHeight)
    ) {
        Image(
            bitmap = glassBg,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            when (kind) {
                WidgetKind.CLOCK -> {
                    val hAlign = when (custom.clockAlignment) {
                        HorizontalSlot.LEFT -> Alignment.Start
                        HorizontalSlot.CENTER -> Alignment.CenterHorizontally
                        HorizontalSlot.RIGHT -> Alignment.End
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = hAlign
                    ) {
                        if (custom.clockMetaPosition == VerticalSlot.TOP && (custom.clockShowDate || custom.clockShowAlarm)) {
                            Text(
                                text = listOfNotNull(
                                    if (custom.clockShowDate) "JUE, 17 DIC" else null,
                                    if (custom.clockShowAlarm) "⏰ 07:30" else null
                                ).joinToString("  •  "),
                                color = Color(glass.style.secondaryTextColor),
                                fontSize = 11.sp
                            )
                        }
                        if (custom.clockFormat == ClockDisplayFormat.ANALOG_GLASS) {
                            val dial = remember(glass, cScale) {
                                LiquidGlassRenderer.renderAnalogClock(context, (76f * cScale).coerceIn(58f, 110f), glass).asImageBitmap()
                            }
                            Image(
                                bitmap = dial,
                                contentDescription = null,
                                modifier = Modifier.size((74f * cScale).coerceIn(54f, 106f).dp)
                            )
                        } else {
                            val digitsBmp = remember(
                                custom.clockFormat,
                                custom.clockFont,
                                custom.clockNumberFormat,
                                custom.clockWeightLevel,
                                custom.clockOutlineWidthDp,
                                custom.clockFillColor,
                                custom.clockOutlineColor,
                                custom.clockAlignment,
                                custom.clockUse24h,
                                custom.contentScalePercent
                            ) {
                                LiquidGlassRenderer.renderClockDigitsBitmap(
                                    context = context,
                                    widthDp = 300f,
                                    heightDp = 90f,
                                    custom = custom,
                                    hour24 = 9,
                                    minuteVal = 45
                                ).asImageBitmap()
                            }
                            Image(
                                bitmap = digitsBmp,
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth().height(84.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        if (custom.clockMetaPosition == VerticalSlot.BOTTOM && (custom.clockShowDate || custom.clockShowAlarm)) {
                            Text(
                                text = listOfNotNull(
                                    if (custom.clockShowDate) "JUE, 17 DIC" else null,
                                    if (custom.clockShowAlarm) "⏰ 07:30" else null
                                ).joinToString("  •  "),
                                color = Color(glass.style.secondaryTextColor),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                WidgetKind.WEATHER -> {
                    val tempBmp = remember(glass, custom.weatherFont, custom.weatherFormat, custom.weatherIconPosition, weatherData.temperatureC, cScale) {
                        LiquidGlassRenderer.renderWeatherTemperatureBitmap(
                            context = context,
                            tempText = "${weatherData.temperatureC}°",
                            fontFamily = custom.weatherFont,
                            textColor = glass.style.primaryTextColor,
                            spSize = (38f * cScale).coerceIn(28f, 54f),
                            centered = custom.weatherFormat == WeatherDisplayFormat.HERO_CENTER || custom.weatherIconPosition == HorizontalSlot.CENTER
                        ).asImageBitmap()
                    }
                    val weatherIllu = remember(weatherData.weatherCode, weatherData.isDay, custom.weatherIconPack, cScale) {
                        LiquidGlassRenderer.renderWeatherIllustration(
                            context = context,
                            weatherCode = weatherData.weatherCode,
                            isDay = weatherData.isDay,
                            pack = custom.weatherIconPack,
                            sizeDp = (54f * cScale).coerceIn(40f, 76f)
                        ).asImageBitmap()
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (custom.weatherShowCity) {
                            Text(
                                text = weatherData.cityName,
                                color = Color(glass.style.primaryTextColor),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = if (custom.weatherFormat == WeatherDisplayFormat.HERO_CENTER) TextAlign.Center else TextAlign.Start,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (custom.weatherShowLocality) {
                            Text(
                                text = weatherData.localityLabel,
                                color = Color(glass.style.secondaryTextColor),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = if (custom.weatherFormat == WeatherDisplayFormat.HERO_CENTER) TextAlign.Center else TextAlign.Start,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (custom.weatherShowIcon && custom.weatherIconPosition == HorizontalSlot.LEFT) {
                                Image(bitmap = weatherIllu, contentDescription = null, modifier = Modifier.size(44.dp))
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = if (custom.weatherFormat == WeatherDisplayFormat.HERO_CENTER || custom.weatherIconPosition == HorizontalSlot.CENTER) Alignment.CenterHorizontally else Alignment.Start
                            ) {
                                Image(bitmap = tempBmp, contentDescription = null, modifier = Modifier.height(38.dp), contentScale = ContentScale.Fit)
                                if (custom.weatherShowCondition) {
                                    Text(weatherData.conditionLabel, color = Color(glass.style.secondaryTextColor), fontSize = 11.sp)
                                }
                            }
                            if (custom.weatherShowIcon && custom.weatherIconPosition == HorizontalSlot.RIGHT && custom.weatherFormat != WeatherDisplayFormat.HERO_CENTER) {
                                Image(bitmap = weatherIllu, contentDescription = null, modifier = Modifier.size(44.dp))
                            }
                        }
                        if (custom.weatherShowHighLow || custom.weatherShowHumidityWind) {
                            Text(
                                text = listOfNotNull(
                                    if (custom.weatherShowHighLow) "Máx ${weatherData.highC}° / Mín ${weatherData.lowC}°" else null,
                                    if (custom.weatherShowHumidityWind) "${weatherData.humidityPercent}% • ${weatherData.windKmh} km/h" else null
                                ).joinToString("  •  "),
                                color = Color(glass.style.secondaryTextColor),
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                WidgetKind.CALENDAR -> {
                    if (custom.calendarFormat == CalendarDisplayFormat.MONTH_GRID) {
                        val monthBmp = remember(glass, custom.calendarShowHolidays, cScale) {
                            val data = CalendarRepository.loadMonthData(context, custom.calendarShowHolidays)
                            LiquidGlassRenderer.renderMonthCalendarGrid(
                                context = context,
                                widthDp = 310f,
                                heightDp = 185f,
                                data = data,
                                config = glass,
                                showHolidays = custom.calendarShowHolidays,
                                contentScale = cScale
                            ).asImageBitmap()
                        }
                        Image(
                            bitmap = monthBmp,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val showBadge = custom.calendarShowDateBadge && custom.calendarFormat != CalendarDisplayFormat.TIMELINE_ONLY
                            if (showBadge && custom.calendarBadgePosition == HorizontalSlot.LEFT) {
                                DayBadgeMini(glass)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                val events = (calSnapshot as? CalendarSnapshot.Loaded)?.events.orEmpty()
                                val count = if (custom.calendarFormat == CalendarDisplayFormat.NEXT_FOCUS) 1 else custom.calendarMaxEvents
                                if (events.isEmpty()) {
                                    Text("Agenda próxima (Ejemplo)", color = Color(glass.style.primaryTextColor), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    if (custom.calendarShowEventTime) {
                                        Text("Hoy 16:00 • Reunión", color = Color(glass.style.secondaryTextColor), fontSize = 11.sp)
                                    }
                                } else {
                                    events.take(count).forEach { ev ->
                                        Text(ev.title, color = Color(glass.style.primaryTextColor), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (custom.calendarShowEventTime) {
                                            Text(ev.timeLabel, color = Color(glass.style.secondaryTextColor), fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                            if (showBadge && custom.calendarBadgePosition == HorizontalSlot.RIGHT) {
                                DayBadgeMini(glass)
                            }
                        }
                    }
                }

                WidgetKind.MEDIA -> {
                    if (isFullArtMedia) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (custom.mediaShowSourceBadge) {
                                    Text(mediaSnapshot.sourceLabel, color = Color(0xFF1ED760), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                if (custom.mediaShowSpotifyShortcuts) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(mediaSnapshot.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (custom.mediaShowArtist) {
                                    Text(mediaSnapshot.artist, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, maxLines = 1)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (custom.mediaShowSeekButtons) Text("-15s", color = Color.White, fontSize = 10.sp)
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF1ED760), modifier = Modifier.size(22.dp))
                                    Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    if (custom.mediaShowSeekButtons) Text("+15s", color = Color.White, fontSize = 10.sp)
                                }
                            }
                            if (custom.mediaShowSpotifyShortcuts) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("🔀", fontSize = 11.sp)
                                    Text("${mediaSnapshot.elapsedLabel} / ${mediaSnapshot.durationLabel}", color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp)
                                    Text("🔁  📚", fontSize = 11.sp)
                                }
                            }
                        }
                    } else {
                        val orb = remember(glass, mediaSnapshot.albumArt, mediaSnapshot.isPlaying) {
                            LiquidGlassRenderer.renderCenteredSongOrb(context, mediaSnapshot.albumArt, mediaSnapshot.isPlaying, true, glass, 56f).asImageBitmap()
                        }
                        val showArt = custom.mediaShowAlbumArt && custom.mediaFormat != MediaDisplayFormat.MINIMAL_BAR
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (showArt && custom.mediaFormat == MediaDisplayFormat.LEFT_COVER) {
                                Image(bitmap = orb, contentDescription = null, modifier = Modifier.size(56.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                if (custom.mediaShowSourceBadge) {
                                    Text(mediaSnapshot.sourceLabel, color = Color(0xFF1ED760), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(mediaSnapshot.title, color = Color(glass.style.primaryTextColor), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (custom.mediaShowArtist) {
                                    Text(mediaSnapshot.artist, color = Color(glass.style.secondaryTextColor), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (showArt && custom.mediaFormat == MediaDisplayFormat.CENTERED_ORB) {
                                Image(bitmap = orb, contentDescription = null, modifier = Modifier.size(56.dp))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (custom.mediaShowSpotifyShortcuts) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF1ED760), modifier = Modifier.size(18.dp))
                                    Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (showArt && custom.mediaFormat == MediaDisplayFormat.RIGHT_COVER) {
                                Image(bitmap = orb, contentDescription = null, modifier = Modifier.size(56.dp))
                            }
                        }
                    }
                }

                WidgetKind.HEADPHONES -> {
                    val ringBmp = remember(glass, btStatus) {
                        LiquidGlassRenderer.renderBatteryRing(context, 56f, btStatus.batteryPercent, btStatus.isConnected, glass).asImageBitmap()
                    }
                    val barBmp = remember(glass, btStatus) {
                        LiquidGlassRenderer.renderBatteryBar(context, 220f, 16f, btStatus.batteryPercent, btStatus.isConnected, glass).asImageBitmap()
                    }
                    val pctLabel = btStatus.batteryPercent?.let { "$it%" } ?: if (btStatus.isConnected) "ON" else "--%"

                    if (custom.headphonesFormat == HeadphonesDisplayFormat.RING_CENTERED ||
                        (custom.headphonesFormat == HeadphonesDisplayFormat.RING_SPLIT && custom.headphonesRingPosition == HorizontalSlot.CENTER)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(bitmap = ringBmp, contentDescription = null, modifier = Modifier.size(54.dp))
                                if (custom.headphonesShowPercent) {
                                    Text(pctLabel, color = Color(glass.style.primaryTextColor), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (custom.headphonesShowName) {
                                Text(btStatus.deviceName, color = Color(glass.style.primaryTextColor), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (custom.headphonesFormat != HeadphonesDisplayFormat.LIQUID_BAR && custom.headphonesRingPosition == HorizontalSlot.LEFT) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(bitmap = ringBmp, contentDescription = null, modifier = Modifier.size(54.dp))
                                    if (custom.headphonesShowPercent) {
                                        Text(pctLabel, color = Color(glass.style.primaryTextColor), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                if (custom.headphonesShowBadge) {
                                    Text(if (btStatus.isConnected) "ACTIVO" else "AUDÍFONOS", color = Color(glass.style.accentColor), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                if (custom.headphonesShowName) {
                                    Text(btStatus.deviceName, color = Color(glass.style.primaryTextColor), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                if (custom.headphonesShowStatus) {
                                    Text(btStatus.connectionTypeLabel, color = Color(glass.style.secondaryTextColor), fontSize = 11.sp)
                                }
                                if (custom.headphonesFormat == HeadphonesDisplayFormat.LIQUID_BAR) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Image(bitmap = barBmp, contentDescription = null, modifier = Modifier.fillMaxWidth().height(14.dp), contentScale = ContentScale.FillBounds)
                                }
                            }
                            if (custom.headphonesFormat != HeadphonesDisplayFormat.LIQUID_BAR && custom.headphonesRingPosition == HorizontalSlot.RIGHT) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(bitmap = ringBmp, contentDescription = null, modifier = Modifier.size(54.dp))
                                    if (custom.headphonesShowPercent) {
                                        Text(pctLabel, color = Color(glass.style.primaryTextColor), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                WidgetKind.DASHBOARD -> {
                    val orb = remember(glass, mediaSnapshot.albumArt, mediaSnapshot.isPlaying) {
                        LiquidGlassRenderer.renderCenteredSongOrb(context, mediaSnapshot.albumArt, mediaSnapshot.isPlaying, true, glass, 46f).asImageBitmap()
                    }
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (custom.dashboardFormat != DashboardDisplayFormat.MEDIA_TOP_BENTO &&
                            (custom.dashboardShowClock || custom.dashboardShowWeather || custom.dashboardShowHeadphones)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (custom.dashboardShowClock) {
                                    Text("15:40", color = Color(glass.style.primaryTextColor), fontSize = 18.sp, fontWeight = FontWeight.Light)
                                }
                                if (custom.dashboardShowWeather) {
                                    Text("${weatherData.temperatureC}° ${weatherData.cityName}", color = Color(glass.style.secondaryTextColor), fontSize = 11.sp)
                                }
                                if (custom.dashboardShowHeadphones) {
                                    Text("🎧 ${btStatus.batteryPercent ?: "--"}%", color = Color(glass.style.accentColor), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (custom.dashboardShowMedia) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(bitmap = orb, contentDescription = null, modifier = Modifier.size(44.dp))
                                Text(mediaSnapshot.title, color = Color(glass.style.primaryTextColor), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (custom.dashboardShowSpotifyShortcuts) {
                                    Text("♥   🔀   ⏮  ▶  ⏭   🔍   📚", color = Color(glass.style.secondaryTextColor), fontSize = 10.sp)
                                }
                            }
                        }
                        if (custom.dashboardFormat == DashboardDisplayFormat.MEDIA_TOP_BENTO &&
                            (custom.dashboardShowClock || custom.dashboardShowWeather || custom.dashboardShowHeadphones)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (custom.dashboardShowClock) Text("15:40", color = Color(glass.style.primaryTextColor), fontSize = 15.sp)
                                if (custom.dashboardShowWeather) Text("${weatherData.temperatureC}°", color = Color(glass.style.secondaryTextColor), fontSize = 11.sp)
                                if (custom.dashboardShowHeadphones) Text("🎧 ${btStatus.batteryPercent ?: "--"}%", color = Color(glass.style.accentColor), fontSize = 11.sp)
                            }
                        }
                        if (custom.dashboardShowCalendar) {
                            Text("📅 Próximos eventos de agenda", color = Color(glass.style.secondaryTextColor), fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchGroup(
    title: String,
    selected: GlassColorSwatch,
    onSelect: (GlassColorSwatch) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = Color(0xFF7DE8FF),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassColorSwatch.entries.forEach { swatch ->
                val isSelected = swatch == selected
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) Color(0xFF7DE8FF).copy(alpha = 0.24f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) Color(0xFF7DE8FF) else Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelect(swatch) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(
                                if (swatch == GlassColorSwatch.TRANSPARENT) Color.Transparent
                                else Color(swatch.colorInt)
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                    )
                    Text(
                        text = swatch.label,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun DayBadgeMini(glass: GlassConfig) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("JUE", color = Color(glass.style.accentColor), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text("17", color = Color(glass.style.primaryTextColor), fontSize = 22.sp, fontWeight = FontWeight.Light)
        Text("DIC", color = Color(glass.style.secondaryTextColor), fontSize = 9.sp)
    }
}

@Composable
private fun <T> OptionChipGroup(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = Color(0xFF7DE8FF),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) Color(0xFF7DE8FF).copy(alpha = 0.25f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .border(
                            width = if (isSelected) 1.4.dp else 1.dp,
                            color = if (isSelected) Color(0xFF7DE8FF) else Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelect(value) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun EditorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Text(text = label, color = Color.White, fontSize = 12.sp)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF7DE8FF),
                activeTrackColor = Color(0xFF7DE8FF),
                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
            )
        )
    }
}
