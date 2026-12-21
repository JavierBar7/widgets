package com.liquidglass.widgets.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.liquidglass.widgets.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class WeatherData(
    val temperatureC: Int,
    val highC: Int,
    val lowC: Int,
    val humidityPercent: Int,
    val windKmh: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val conditionLabel: String,
    val cityName: String,
    val localityLabel: String,
    val updatedAtMillis: Long
) {
    val iconRes: Int
        get() = when (weatherCode) {
            0, 1 -> R.drawable.ic_weather_sun
            2 -> R.drawable.ic_weather_partly_cloudy
            3, 45, 48 -> R.drawable.ic_weather_cloud
            51, 53, 55, 61, 63, 65, 80, 81, 82 -> R.drawable.ic_weather_rain
            71, 73, 75, 77, 85, 86 -> R.drawable.ic_weather_snow
            95, 96, 99 -> R.drawable.ic_weather_storm
            else -> R.drawable.ic_weather_partly_cloudy
        }
}

object WeatherRepository {
    private const val PREFS = "weather_cache_prefs"
    private const val KEY_TEMP = "temp"
    private const val KEY_HIGH = "high"
    private const val KEY_LOW = "low"
    private const val KEY_HUMIDITY = "humidity"
    private const val KEY_WIND = "wind"
    private const val KEY_CODE = "code"
    private const val KEY_IS_DAY = "is_day"
    private const val KEY_CITY = "city"
    private const val KEY_LOCALITY = "locality"
    private const val KEY_UPDATED = "updated"
    private const val KEY_CUSTOM_LAT = "custom_lat"
    private const val KEY_CUSTOM_LON = "custom_lon"
    private const val KEY_CUSTOM_CITY = "custom_city"
    private const val KEY_USE_CUSTOM = "use_custom_city"

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun getCachedWeather(context: Context): WeatherData {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val code = p.getInt(KEY_CODE, 2)
        val city = p.getString(KEY_CITY, "Ubicación") ?: "Ubicación"
        val locality = p.getString(KEY_LOCALITY, "Permite GPS o busca ciudad") ?: "Permite GPS o busca ciudad"
        return WeatherData(
            temperatureC = p.getInt(KEY_TEMP, 22),
            highC = p.getInt(KEY_HIGH, 26),
            lowC = p.getInt(KEY_LOW, 15),
            humidityPercent = p.getInt(KEY_HUMIDITY, 54),
            windKmh = p.getInt(KEY_WIND, 12),
            weatherCode = code,
            isDay = p.getBoolean(KEY_IS_DAY, true),
            conditionLabel = conditionForCode(code),
            cityName = city,
            localityLabel = locality,
            updatedAtMillis = p.getLong(KEY_UPDATED, 0L)
        )
    }

    fun setCustomCity(context: Context, city: String, locality: String, lat: Double, lon: Double) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_USE_CUSTOM, true)
            putString(KEY_CUSTOM_CITY, city)
            putString(KEY_LOCALITY, locality)
            putFloat(KEY_CUSTOM_LAT, lat.toFloat())
            putFloat(KEY_CUSTOM_LON, lon.toFloat())
        }
    }

    fun enableGpsLocation(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_USE_CUSTOM, false)
        }
    }

    suspend fun searchAndSetCity(context: Context, query: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encoded = URLEncoder.encode(query.trim(), "UTF-8")
                val url = URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=es")
                val body = httpGet(url)
                val results = JSONObject(body).optJSONArray("results")
                    ?: error("Ciudad no encontrada")
                if (results.length() == 0) error("Ciudad no encontrada")
                val first = results.getJSONObject(0)
                val name = first.getString("name")
                val admin1 = first.optString("admin1", "")
                val country = first.optString("country", "")
                val locality = listOf(admin1, country).filter { it.isNotBlank() }.joinToString(", ")
                    .ifBlank { name }
                val lat = first.getDouble("latitude")
                val lon = first.getDouble("longitude")
                setCustomCity(context, name, locality, lat, lon)
                name
            }
        }

    suspend fun refreshWeather(context: Context): Result<WeatherData> = withContext(Dispatchers.IO) {
        runCatching {
            val resolved = resolveCoordinates(context)
            val endpoint =
                "https://api.open-meteo.com/v1/forecast?latitude=${resolved.lat}&longitude=${resolved.lon}" +
                    "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m,is_day" +
                    "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1"
            val json = JSONObject(httpGet(URL(endpoint)))
            val current = json.getJSONObject("current")
            val daily = json.getJSONObject("daily")

            val temp = current.getDouble("temperature_2m").roundToInt()
            val humidity = current.getInt("relative_humidity_2m")
            val code = current.getInt("weather_code")
            val wind = current.getDouble("wind_speed_10m").roundToInt()
            val isDay = current.optInt("is_day", 1) == 1
            val high = daily.getJSONArray("temperature_2m_max").getDouble(0).roundToInt()
            val low = daily.getJSONArray("temperature_2m_min").getDouble(0).roundToInt()

            val data = WeatherData(
                temperatureC = temp,
                highC = high,
                lowC = low,
                humidityPercent = humidity,
                windKmh = wind,
                weatherCode = code,
                isDay = isDay,
                conditionLabel = conditionForCode(code),
                cityName = resolved.city,
                localityLabel = resolved.locality,
                updatedAtMillis = System.currentTimeMillis()
            )
            saveCache(context, data)
            data
        }
    }

    private fun saveCache(context: Context, data: WeatherData) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putInt(KEY_TEMP, data.temperatureC)
            putInt(KEY_HIGH, data.highC)
            putInt(KEY_LOW, data.lowC)
            putInt(KEY_HUMIDITY, data.humidityPercent)
            putInt(KEY_WIND, data.windKmh)
            putInt(KEY_CODE, data.weatherCode)
            putBoolean(KEY_IS_DAY, data.isDay)
            putString(KEY_CITY, data.cityName)
            putString(KEY_LOCALITY, data.localityLabel)
            putLong(KEY_UPDATED, data.updatedAtMillis)
        }
    }

    private data class ResolvedLoc(
        val lat: Double,
        val lon: Double,
        val city: String,
        val locality: String
    )

    @SuppressLint("MissingPermission")
    private suspend fun resolveCoordinates(context: Context): ResolvedLoc {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val forceCustom = prefs.getBoolean(KEY_USE_CUSTOM, false)

        if (!forceCustom && hasLocationPermission(context)) {
            val location = fetchCurrentOrLastLocation(context)
            if (location != null) {
                val (city, locality) = reverseGeocodePlace(context, location.latitude, location.longitude)
                return ResolvedLoc(
                    lat = location.latitude,
                    lon = location.longitude,
                    city = city,
                    locality = locality
                )
            }
        }

        val customCity = prefs.getString(KEY_CUSTOM_CITY, null)
        if (!customCity.isNullOrBlank() && prefs.contains(KEY_CUSTOM_LAT)) {
            return ResolvedLoc(
                lat = prefs.getFloat(KEY_CUSTOM_LAT, 19.4326f).toDouble(),
                lon = prefs.getFloat(KEY_CUSTOM_LON, -99.1332f).toDouble(),
                city = customCity,
                locality = prefs.getString(KEY_LOCALITY, customCity) ?: customCity
            )
        }

        return ResolvedLoc(19.4326, -99.1332, "Ciudad de México", "Centro • GPS inactivo")
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchCurrentOrLastLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).filter {
            try {
                lm.isProviderEnabled(it)
            } catch (_: Exception) {
                false
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && providers.isNotEmpty()) {
            val fresh = withTimeoutOrNull(4500L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val cancelSignal = CancellationSignal()
                    cont.invokeOnCancellation { cancelSignal.cancel() }
                    try {
                        lm.getCurrentLocation(
                            providers.first(),
                            cancelSignal,
                            ContextCompat.getMainExecutor(context)
                        ) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (fresh != null) return fresh
        }

        return lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodePlace(context: Context, lat: Double, lon: Double): Pair<String, String> {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull()
            if (addr != null) {
                val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: "Mi ubicación"
                val detailParts = listOfNotNull(
                    addr.subLocality,
                    addr.subAdminArea?.takeIf { it != city },
                    addr.adminArea?.takeIf { it != city }
                ).distinct()
                val locality = if (detailParts.isNotEmpty()) {
                    detailParts.joinToString(", ")
                } else {
                    addr.countryName ?: "GPS activo"
                }
                city to locality
            } else {
                "Ubicación GPS" to String.format(Locale.US, "%.3f, %.3f", lat, lon)
            }
        } catch (_: Exception) {
            "Ubicación GPS" to String.format(Locale.US, "%.3f, %.3f", lat, lon)
        }
    }

    private fun httpGet(url: URL): String {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    fun conditionForCode(code: Int): String = when (code) {
        0 -> "Despejado"
        1 -> "Mayormente claro"
        2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Niebla"
        51, 53, 55 -> "Llovizna"
        61, 63, 65 -> "Lluvia"
        71, 73, 75, 77 -> "Nieve"
        80, 81, 82 -> "Chubascos"
        85, 86 -> "Nieve ligera"
        95, 96, 99 -> "Tormenta"
        else -> "Clima variable"
    }
}
