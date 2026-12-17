package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.URL
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.resume
import kotlin.math.roundToInt

enum class WeatherCondition {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    THUNDERSTORM
}

data class WeatherState(
    val temperatureC: Double? = null,
    val condition: WeatherCondition? = null,
    val isLoading: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val hasError: Boolean = false,
    val lastUpdatedMs: Long = 0L
) {
    val isAvailable: Boolean
        get() = temperatureC != null && condition != null

    fun formattedTemperature(useFahrenheit: Boolean): String? {
        val tempC = temperatureC ?: return null
        val displayValue = if (useFahrenheit) {
            (tempC * 9.0 / 5.0 + 32.0).roundToInt()
        } else {
            tempC.roundToInt()
        }
        return "$displayValue°"
    }

    fun formattedTemperatureWithUnit(useFahrenheit: Boolean): String? {
        val base = formattedTemperature(useFahrenheit) ?: return null
        return if (useFahrenheit) "${base}F" else "${base}C"
    }
}

object WeatherMonitor {

    private const val REFRESH_INTERVAL_MS = 30L * 60L * 1000L
    private const val LOCATION_STALE_MS = 2L * 60L * 60L * 1000L
    private const val LOCATION_TIMEOUT_MS = 4_000L
    private const val NETWORK_TIMEOUT_MS = 8_000

    private val refreshMutex = Mutex()
    private val _weatherState = MutableStateFlow(WeatherState())
    val weatherState: StateFlow<WeatherState> = _weatherState.asStateFlow()

    fun hasCoarseLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun syncPermissionState(context: Context) {
        val granted = hasCoarseLocationPermission(context)
        val current = _weatherState.value
        if (current.hasLocationPermission != granted) {
            _weatherState.value = current.copy(hasLocationPermission = granted)
        }
    }

    suspend fun refreshIfNeeded(context: Context, force: Boolean = false) {
        val appContext = context.applicationContext
        refreshMutex.withLock {
            val hasPerm = hasCoarseLocationPermission(appContext)
            val current = _weatherState.value
            val now = System.currentTimeMillis()

            if (!force && current.isAvailable && (now - current.lastUpdatedMs) < REFRESH_INTERVAL_MS) {
                if (current.hasLocationPermission != hasPerm) {
                    _weatherState.value = current.copy(hasLocationPermission = hasPerm)
                }
                return
            }

            _weatherState.value = current.copy(
                hasLocationPermission = hasPerm,
                isLoading = true,
                hasError = false
            )

            // Prefer Android coarse device location when permitted, then fall back to approximate
            // network/IP coordinates if no device location fix is available (e.g. indoors or emulator).
            val coords = resolveDeviceCoordinates(appContext, hasPerm)
                ?: resolveApproximateIpCoordinates()

            if (coords == null) {
                _weatherState.value = _weatherState.value.copy(
                    hasLocationPermission = hasPerm,
                    isLoading = false,
                    hasError = !_weatherState.value.isAvailable
                )
                return
            }

            val fetched = fetchOpenMeteoWeather(coords.first, coords.second)
            if (fetched != null) {
                _weatherState.value = WeatherState(
                    temperatureC = fetched.first,
                    condition = fetched.second,
                    isLoading = false,
                    hasLocationPermission = hasPerm,
                    hasError = false,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            } else {
                _weatherState.value = _weatherState.value.copy(
                    hasLocationPermission = hasPerm,
                    isLoading = false,
                    hasError = !_weatherState.value.isAvailable
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun resolveDeviceCoordinates(
        context: Context,
        hasPerm: Boolean
    ): Pair<Double, Double>? {
        if (!hasPerm) return null
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val candidateProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }

        val lastKnown = candidateProviders
            .mapNotNull { provider ->
                runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            }
            .maxByOrNull { it.time }

        val now = System.currentTimeMillis()
        if (lastKnown != null && (now - lastKnown.time) < LOCATION_STALE_MS) {
            return lastKnown.latitude to lastKnown.longitude
        }

        val activeProviders = candidateProviders
            .filter { it != LocationManager.PASSIVE_PROVIDER }
            .filter { provider ->
                runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
            }

        if (activeProviders.isNotEmpty()) {
            val freshLocation = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
                raceLocationProviders(context, locationManager, activeProviders)
            }
            if (freshLocation != null) {
                return freshLocation.latitude to freshLocation.longitude
            }
        }

        return lastKnown?.let { it.latitude to it.longitude }
    }

    private suspend fun raceLocationProviders(
        context: Context,
        locationManager: LocationManager,
        providers: List<String>
    ): Location? = coroutineScope {
        val deferreds = providers.map { provider ->
            async { requestSingleLocation(context, locationManager, provider) }
        }
        try {
            val remaining = deferreds.toMutableList()
            while (remaining.isNotEmpty()) {
                val (winner, location) = select<Pair<kotlinx.coroutines.Deferred<Location?>, Location?>> {
                    remaining.forEach { deferred ->
                        deferred.onAwait { result -> deferred to result }
                    }
                }
                remaining.remove(winner)
                if (location != null) {
                    return@coroutineScope location
                }
            }
            null
        } finally {
            deferreds.forEach { it.cancel() }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleLocation(
        context: Context,
        locationManager: LocationManager,
        provider: String
    ): Location? = suspendCancellableCoroutine { continuation ->
        val cancellationSignal = CancellationSignal()
        continuation.invokeOnCancellation { cancellationSignal.cancel() }

        runCatching {
            LocationManagerCompat.getCurrentLocation(
                locationManager,
                provider,
                cancellationSignal,
                ContextCompat.getMainExecutor(context)
            ) { location ->
                if (continuation.isActive) {
                    continuation.resume(location)
                }
            }
        }.onFailure {
            if (continuation.isActive) {
                continuation.resume(null)
            }
        }
    }

    private suspend fun resolveApproximateIpCoordinates(): Pair<Double, Double>? =
        withContext(Dispatchers.IO) {
            fetchIpGeoJson("https://get.geojs.io/v1/ip/geo.json")
                ?: fetchIpGeoJson("https://ipwho.is/")
        }

    private fun fetchIpGeoJson(endpoint: String): Pair<Double, Double>? {
        var connection: HttpsURLConnection? = null
        return try {
            connection = (URL(endpoint).openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = NETWORK_TIMEOUT_MS
                readTimeout = NETWORK_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "NocturneAndroid/3.0")
            }
            if (connection.responseCode !in 200..299) {
                return null
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            if (json.has("success") && !json.optBoolean("success", true)) {
                return null
            }
            val lat = json.optString("latitude", "").toDoubleOrNull() ?: return null
            val lon = json.optString("longitude", "").toDoubleOrNull() ?: return null
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
            lat to lon
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private suspend fun fetchOpenMeteoWeather(
        latitude: Double,
        longitude: Double
    ): Pair<Double, WeatherCondition>? = withContext(Dispatchers.IO) {
        val latStr = String.format(Locale.US, "%.4f", latitude)
        val lonStr = String.format(Locale.US, "%.4f", longitude)
        val endpoint = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latStr&longitude=$lonStr&current=temperature_2m,weather_code,is_day&timezone=auto"

        var connection: HttpsURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = NETWORK_TIMEOUT_MS
                readTimeout = NETWORK_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "NocturneAndroid/3.0")
            }

            if (connection.responseCode !in 200..299) {
                return@withContext null
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val current = JSONObject(body).optJSONObject("current") ?: return@withContext null
            if (!current.has("temperature_2m") || !current.has("weather_code")) {
                return@withContext null
            }

            val tempC = current.getDouble("temperature_2m")
            val weatherCode = current.getInt("weather_code")
            val isDay = current.optInt("is_day", 1) == 1
            tempC to mapWmoCodeToCondition(weatherCode, isDay)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun mapWmoCodeToCondition(code: Int, isDay: Boolean): WeatherCondition = when (code) {
        0 -> if (isDay) WeatherCondition.CLEAR_DAY else WeatherCondition.CLEAR_NIGHT
        1, 2 -> WeatherCondition.PARTLY_CLOUDY
        3 -> WeatherCondition.CLOUDY
        45, 48 -> WeatherCondition.FOG
        51, 53, 55, 56, 57 -> WeatherCondition.DRIZZLE
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95, 96, 99 -> WeatherCondition.THUNDERSTORM
        else -> WeatherCondition.CLOUDY
    }
}
