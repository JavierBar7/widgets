package com.liquidglass.widgets

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.liquidglass.widgets.bluetooth.BluetoothBatteryMonitor
import com.liquidglass.widgets.calendar.CalendarRepository
import com.liquidglass.widgets.calendar.CalendarSnapshot
import com.liquidglass.widgets.media.MediaControllerHelper
import com.liquidglass.widgets.theme.GlassConfig
import com.liquidglass.widgets.theme.GlassDesignVariant
import com.liquidglass.widgets.theme.GlassPreferences
import com.liquidglass.widgets.theme.GlassStyle
import com.liquidglass.widgets.theme.LiquidGlassRenderer
import com.liquidglass.widgets.theme.WidgetConfigStore
import com.liquidglass.widgets.theme.WidgetKind
import com.liquidglass.widgets.weather.WeatherRepository
import com.liquidglass.widgets.weather.WeatherSyncWorker
import com.liquidglass.widgets.widgets.CalendarWidgetProvider
import com.liquidglass.widgets.widgets.ClockWidgetProvider
import com.liquidglass.widgets.widgets.DashboardWidgetProvider
import com.liquidglass.widgets.widgets.HeadphonesBatteryWidgetProvider
import com.liquidglass.widgets.widgets.MediaWidgetProvider
import com.liquidglass.widgets.widgets.WeatherWidgetProvider
import com.liquidglass.widgets.widgets.WidgetBroadcasts
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF7DE8FF),
                    background = Color(0xFF070C18),
                    surface = Color(0xFF10192D)
                )
            ) {
                LiquidGlassStudioScreen()
            }
        }
    }
}

@Composable
private fun LiquidGlassStudioScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var config by remember { mutableStateOf(GlassPreferences.getConfig(context)) }
    var weatherData by remember { mutableStateOf(WeatherRepository.getCachedWeather(context)) }
    var btStatus by remember { mutableStateOf(BluetoothBatteryMonitor.getHeadphonesStatus(context)) }
    var mediaSnapshot by remember { mutableStateOf(MediaControllerHelper.getCurrentSnapshot(context)) }
    var calSnapshot by remember { mutableStateOf(CalendarRepository.loadUpcomingEvents(context)) }
    var cityInput by remember { mutableStateOf("") }
    var editingKind by remember { mutableStateOf<WidgetKind?>(null) }
    var configVersion by remember { mutableStateOf(0) }

    var hasCalendarPerm by remember { mutableStateOf(hasPermission(context, Manifest.permission.READ_CALENDAR)) }
    var hasLocationPerm by remember { mutableStateOf(WeatherRepository.hasLocationPermission(context)) }
    var hasBluetoothPerm by remember { mutableStateOf(BluetoothBatteryMonitor.hasBluetoothPermission(context)) }
    var hasMediaAccess by remember { mutableStateOf(MediaControllerHelper.hasNotificationAccess(context)) }

    fun reloadAllData() {
        config = GlassPreferences.getConfig(context)
        weatherData = WeatherRepository.getCachedWeather(context)
        btStatus = BluetoothBatteryMonitor.getHeadphonesStatus(context)
        mediaSnapshot = MediaControllerHelper.getCurrentSnapshot(context)
        calSnapshot = CalendarRepository.loadUpcomingEvents(context)
        hasCalendarPerm = hasPermission(context, Manifest.permission.READ_CALENDAR)
        hasLocationPerm = WeatherRepository.hasLocationPermission(context)
        hasBluetoothPerm = BluetoothBatteryMonitor.hasBluetoothPermission(context)
        hasMediaAccess = MediaControllerHelper.hasNotificationAccess(context)
        configVersion++
        WidgetBroadcasts.refreshAllWidgets(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reloadAllData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val locGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (locGranted) {
            WeatherRepository.enableGpsLocation(context)
            scope.launch {
                WeatherRepository.refreshWeather(context)
                WeatherSyncWorker.schedulePeriodic(context)
                reloadAllData()
            }
        } else {
            reloadAllData()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1A3A5F),
                        Color(0xFF111834),
                        Color(0xFF070B14)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Liquid Glass Widgets",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Diseños adaptables • Spotify centrado • Todo en Uno",
                        color = Color(0xFFB8D4F5),
                        fontSize = 12.sp
                    )
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            WeatherRepository.refreshWeather(context)
                            reloadAllData()
                            Toast.makeText(context, "Widgets actualizados", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar", tint = Color.White)
                }
            }

            // Glass Style & Design Variant Selector
            SectionCard(title = "Estilo y Diseño de Cristal Líquido") {
                Text(
                    text = "Acabado del vidrio",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassStyle.entries.forEach { style ->
                        val selected = config.style == style
                        Column(
                            modifier = Modifier
                                .width(138.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Color(style.fillTop).copy(alpha = if (selected) 0.72f else 0.38f)
                                )
                                .border(
                                    width = if (selected) 1.8.dp else 1.dp,
                                    color = if (selected) Color(0xFF7DE8FF) else Color.White.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    GlassPreferences.updateStyle(context, style)
                                    reloadAllData()
                                }
                                .padding(12.dp)
                        ) {
                            Text(
                                text = style.displayName,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = style.subtitle,
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Distribución y reflejo (Diseño)",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassDesignVariant.entries.forEach { variant ->
                        val selected = config.designVariant == variant
                        Column(
                            modifier = Modifier
                                .width(156.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) Color(0xFF7DE8FF).copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.08f)
                                )
                                .border(
                                    width = if (selected) 1.6.dp else 1.dp,
                                    color = if (selected) Color(0xFF7DE8FF) else Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    GlassPreferences.updateDesignVariant(context, variant)
                                    reloadAllData()
                                }
                                .padding(11.dp)
                        ) {
                            Text(
                                text = variant.displayName,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = variant.description,
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LabeledSlider(
                    label = "Opacidad del vidrio: ${config.opacityPercent}%",
                    value = config.opacityPercent.toFloat(),
                    range = 25f..100f
                ) {
                    GlassPreferences.updateOpacity(context, it.toInt())
                    config = GlassPreferences.getConfig(context)
                    WidgetBroadcasts.refreshAllWidgets(context)
                }

                LabeledSlider(
                    label = "Brillo especular: ${config.specularIntensity}%",
                    value = config.specularIntensity.toFloat(),
                    range = 20f..100f
                ) {
                    GlassPreferences.updateSpecular(context, it.toInt())
                    config = GlassPreferences.getConfig(context)
                    WidgetBroadcasts.refreshAllWidgets(context)
                }

                LabeledSlider(
                    label = "Curvatura de bordes: ${config.cornerRadiusDp} dp",
                    value = config.cornerRadiusDp.toFloat(),
                    range = 12f..36f
                ) {
                    GlassPreferences.updateCornerRadius(context, it.toInt())
                    config = GlassPreferences.getConfig(context)
                    WidgetBroadcasts.refreshAllWidgets(context)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Formato 24 horas en Reloj", color = Color.White, fontSize = 13.sp)
                    Switch(
                        checked = config.use24HourClock,
                        onCheckedChange = {
                            GlassPreferences.updateUse24Hour(context, it)
                            reloadAllData()
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vista demo batería audífonos (84%)", color = Color.White, fontSize = 13.sp)
                    Switch(
                        checked = config.demoHeadphonesEnabled,
                        onCheckedChange = {
                            GlassPreferences.updateDemoHeadphones(context, it)
                            reloadAllData()
                        }
                    )
                }
            }

            // Weather city quick search & GPS mode
            SectionCard(title = "Clima: GPS / Localidad (sin API key)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${weatherData.cityName} • ${weatherData.localityLabel}",
                            color = Color.White,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Actualización automática cada 15 min",
                            color = Color(0xFF9EB4D4),
                            fontSize = 10.sp
                        )
                    }
                    Button(
                        onClick = {
                            if (WeatherRepository.hasLocationPermission(context)) {
                                WeatherRepository.enableGpsLocation(context)
                                scope.launch {
                                    WeatherRepository.refreshWeather(context)
                                    reloadAllData()
                                    Toast.makeText(context, "Usando tu ubicación GPS", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                permLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color(0xFF7DE8FF)
                        )
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Usar GPS", fontSize = 11.sp)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("Ej. Madrid, Bogotá, CDMX", fontSize = 13.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF7DE8FF),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    Button(
                        onClick = {
                            if (cityInput.isNotBlank()) {
                                scope.launch {
                                    val result = WeatherRepository.searchAndSetCity(context, cityInput)
                                    result.onSuccess { city ->
                                        WeatherSyncWorker.triggerImmediate(context)
                                        WeatherRepository.refreshWeather(context)
                                        reloadAllData()
                                        Toast.makeText(context, "Ciudad fijada: $city", Toast.LENGTH_SHORT).show()
                                    }.onFailure {
                                        Toast.makeText(context, "No se encontró esa ciudad", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7DE8FF))
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF07101F))
                    }
                }
            }

            // Permissions
            SectionCard(title = "Permisos para datos en tiempo real") {
                PermissionRow(
                    icon = Icons.Rounded.Bluetooth,
                    title = "Bluetooth (Batería de audífonos)",
                    granted = hasBluetoothPerm
                ) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        permLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
                    }
                }
                PermissionRow(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Calendario (Próximos eventos)",
                    granted = hasCalendarPerm
                ) {
                    permLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR))
                }
                PermissionRow(
                    icon = Icons.Rounded.LocationOn,
                    title = "Ubicación GPS (Clima y localidad en vivo)",
                    granted = hasLocationPerm
                ) {
                    permLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
                PermissionRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Acceso a Notificaciones (Spotify y Reproductor)",
                    granted = hasMediaAccess
                ) {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
            }

            Text(
                text = "Tus Widgets Liquid Glass (Responsive)",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            // 1. All-in-one Dashboard Widget
            val dashEffective = remember(config, configVersion) {
                WidgetConfigStore.resolveGlassConfig(context, WidgetKind.DASHBOARD).first
            }
            val orbPreview = remember(dashEffective, mediaSnapshot.albumArt, mediaSnapshot.isPlaying, mediaSnapshot.isSpotify) {
                LiquidGlassRenderer.renderCenteredSongOrb(
                    context = context,
                    source = mediaSnapshot.albumArt,
                    isPlaying = mediaSnapshot.isPlaying,
                    isSpotify = mediaSnapshot.isSpotify,
                    config = dashEffective,
                    sizeDp = 56f
                ).asImageBitmap()
            }

            WidgetPreviewItem(
                title = "1. Panel Todo en Uno (Responsive)",
                subtitle = "Muestra reloj, clima, agenda, batería y Spotify centrado según el tamaño",
                icon = Icons.Rounded.DashboardCustomize,
                config = dashEffective,
                previewHeight = 166.dp,
                previewContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (dashEffective.use24HourClock) "09:55" else "9:55 AM",
                            color = Color(dashEffective.style.primaryTextColor),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Light
                        )
                        Text(
                            text = "${weatherData.temperatureC}° • ${weatherData.cityName}",
                            color = Color(dashEffective.style.secondaryTextColor),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = btStatus.batteryPercent?.let { "🎧 $it%" } ?: "🎧 --%",
                            color = Color(dashEffective.style.accentColor),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            bitmap = orbPreview,
                            contentDescription = null,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mediaSnapshot.title,
                            color = Color(dashEffective.style.primaryTextColor),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${mediaSnapshot.sourceLabel} • ${mediaSnapshot.artist}",
                            color = Color(dashEffective.style.secondaryTextColor),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                onEdit = { editingKind = WidgetKind.DASHBOARD },
                onPin = { pinWidget(context, DashboardWidgetProvider::class.java) }
            )

            // 2. Spotify Media Player Widget
            val mediaEffective = remember(config, configVersion) {
                WidgetConfigStore.resolveGlassConfig(context, WidgetKind.MEDIA).first
            }
            WidgetPreviewItem(
                title = "2. Reproductor Spotify (Ícono Centrado)",
                subtitle = "Carátula al centro + Me gusta, Aleatorio, Repetir, Buscar y Biblioteca",
                icon = Icons.Rounded.MusicNote,
                config = mediaEffective,
                previewHeight = 122.dp,
                previewContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mediaSnapshot.sourceLabel,
                                color = Color(0xFF1ED760),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = mediaSnapshot.title,
                                color = Color(mediaEffective.style.primaryTextColor),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = mediaSnapshot.artist,
                                color = Color(mediaEffective.style.secondaryTextColor),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Image(
                            bitmap = orbPreview,
                            contentDescription = null,
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF1ED760), modifier = Modifier.size(20.dp))
                                Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                },
                onEdit = { editingKind = WidgetKind.MEDIA },
                onPin = { pinWidget(context, MediaWidgetProvider::class.java) }
            )

            // 3. Clock
            val clockEffective = remember(config, configVersion) {
                WidgetConfigStore.resolveGlassConfig(context, WidgetKind.CLOCK).first
            }
            WidgetPreviewItem(
                title = "3. Reloj Liquid Glass",
                subtitle = "Digital, Analógico o Editorial • Posición e info personalizable",
                icon = Icons.Rounded.Schedule,
                config = clockEffective,
                previewContent = {
                    Text(
                        text = if (clockEffective.use24HourClock) "09:55" else "9:55 AM",
                        color = Color(clockEffective.style.primaryTextColor),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Light
                    )
                    Text(
                        text = "JUE, 17 DIC • Alarma 07:30",
                        color = Color(clockEffective.style.secondaryTextColor),
                        fontSize = 12.sp
                    )
                },
                onEdit = { editingKind = WidgetKind.CLOCK },
                onPin = { pinWidget(context, ClockWidgetProvider::class.java) }
            )

            // 4. Weather
            val weatherEffective = remember(config, configVersion) {
                WidgetConfigStore.resolveGlassConfig(context, WidgetKind.WEATHER).first
            }
            WidgetPreviewItem(
                title = "4. Clima Liquid Glass",
                subtitle = "${weatherData.cityName} • ${weatherData.localityLabel}",
                icon = Icons.Rounded.WbSunny,
                config = weatherEffective,
                previewContent = {
                    Text(
                        text = "${weatherData.temperatureC}°C  —  ${weatherData.conditionLabel}",
                        color = Color(weatherEffective.style.primaryTextColor),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Máx ${weatherData.highC}° • Mín ${weatherData.lowC}° • Humedad ${weatherData.humidityPercent}%",
                        color = Color(weatherEffective.style.secondaryTextColor),
                        fontSize = 12.sp
                    )
                },
                onEdit = { editingKind = WidgetKind.WEATHER },
                onPin = { pinWidget(context, WeatherWidgetProvider::class.java) }
            )

            // 5. Calendar
            val calEffective = remember(config, configVersion) {
                WidgetConfigStore.resolveGlassConfig(context, WidgetKind.CALENDAR).first
            }
            WidgetPreviewItem(
                title = "5. Calendario Liquid Glass",
                subtitle = when (val s = calSnapshot) {
                    is CalendarSnapshot.PermissionMissing -> "Requiere permiso de Calendario"
                    is CalendarSnapshot.Loaded -> "${s.events.size} eventos próximos detectados"
                },
                icon = Icons.Rounded.CalendarMonth,
                config = calEffective,
                previewContent = {
                    when (val s = calSnapshot) {
                        is CalendarSnapshot.PermissionMissing -> Text(
                            "Concede permiso de Calendario arriba para ver tus citas",
                            color = Color(calEffective.style.secondaryTextColor),
                            fontSize = 12.sp
                        )
                        is CalendarSnapshot.Loaded -> {
                            val first = s.events.firstOrNull()
                            Text(
                                text = first?.title ?: "Sin eventos próximos",
                                color = Color(calEffective.style.primaryTextColor),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = first?.timeLabel ?: "Agenda despejada los próximos 7 días",
                                color = Color(calEffective.style.secondaryTextColor),
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                onEdit = { editingKind = WidgetKind.CALENDAR },
                onPin = { pinWidget(context, CalendarWidgetProvider::class.java) }
            )

            // 6. Headphones Battery
            val hpEffective = remember(config, configVersion) {
                WidgetConfigStore.resolveGlassConfig(context, WidgetKind.HEADPHONES).first
            }
            WidgetPreviewItem(
                title = "6. Batería de Audífonos Liquid Glass",
                subtitle = btStatus.deviceName,
                icon = Icons.Rounded.Headphones,
                config = hpEffective,
                previewContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val ringBmp = remember(hpEffective, btStatus) {
                            LiquidGlassRenderer.renderBatteryRing(
                                context = context,
                                sizeDp = 60f,
                                batteryPercent = btStatus.batteryPercent,
                                isConnected = btStatus.isConnected,
                                config = hpEffective
                            ).asImageBitmap()
                        }
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                bitmap = ringBmp,
                                contentDescription = null,
                                modifier = Modifier.size(60.dp)
                            )
                            Text(
                                text = btStatus.batteryPercent?.let { "$it%" }
                                    ?: if (btStatus.isConnected) "ON" else "--%",
                                color = Color(hpEffective.style.primaryTextColor),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(
                                text = btStatus.deviceName,
                                color = Color(hpEffective.style.primaryTextColor),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = btStatus.connectionTypeLabel,
                                color = Color(hpEffective.style.secondaryTextColor),
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                onEdit = { editingKind = WidgetKind.HEADPHONES },
                onPin = { pinWidget(context, HeadphonesBatteryWidgetProvider::class.java) }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }

        editingKind?.let { kind ->
            WidgetEditorDialog(
                kind = kind,
                weatherData = weatherData,
                btStatus = btStatus,
                mediaSnapshot = mediaSnapshot,
                calSnapshot = calSnapshot,
                onConfigSaved = { reloadAllData() },
                onPinWidget = {
                    val clazz = when (kind) {
                        WidgetKind.DASHBOARD -> DashboardWidgetProvider::class.java
                        WidgetKind.MEDIA -> MediaWidgetProvider::class.java
                        WidgetKind.CLOCK -> ClockWidgetProvider::class.java
                        WidgetKind.WEATHER -> WeatherWidgetProvider::class.java
                        WidgetKind.CALENDAR -> CalendarWidgetProvider::class.java
                        WidgetKind.HEADPHONES -> HeadphonesBatteryWidgetProvider::class.java
                    }
                    pinWidget(context, clazz)
                },
                onDismiss = { editingKind = null }
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            color = Color(0xFF7DE8FF),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        content()
    }
}

@Composable
private fun LabeledSlider(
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

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(enabled = !granted, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF7DE8FF), modifier = Modifier.size(20.dp))
            Text(text = title, color = Color.White, fontSize = 13.sp)
        }
        if (granted) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Concedido", tint = Color(0xFF72F5B8))
        } else {
            Text(
                text = "Permitir",
                color = Color(0xFF7DE8FF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun WidgetPreviewItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    config: GlassConfig,
    previewHeight: Dp = 108.dp,
    previewContent: @Composable () -> Unit,
    onEdit: () -> Unit,
    onPin: () -> Unit
) {
    val context = LocalContext.current
    val glassBg = remember(config, previewHeight) {
        LiquidGlassRenderer.renderGlassPanel(context, 320f, previewHeight.value, config).asImageBitmap()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = Color(0xFF7DE8FF), modifier = Modifier.size(18.dp))
                Column {
                    Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, color = Color(0xFF9EB4D4), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF7DE8FF).copy(alpha = 0.2f))
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = "Editar widget",
                        tint = Color(0xFF7DE8FF),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Button(
                    onClick = onPin,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Fijar", fontSize = 12.sp)
                }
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Center
            ) {
                previewContent()
            }
        }
    }
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private fun pinWidget(context: Context, providerClass: Class<*>) {
    val manager = AppWidgetManager.getInstance(context)
    val component = ComponentName(context, providerClass)
    if (manager.isRequestPinAppWidgetSupported) {
        manager.requestPinAppWidget(component, null, null)
    } else {
        Toast.makeText(
            context,
            "Mantén presionado el launcher para añadir el widget manualmente",
            Toast.LENGTH_LONG
        ).show()
    }
}
