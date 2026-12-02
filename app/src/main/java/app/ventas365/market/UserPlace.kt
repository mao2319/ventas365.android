package app.ventas365.market

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.util.Locale

/**
 * País y ciudad del usuario (como UserPlace de iOS): el país sale de la
 * región del teléfono y la ciudad de la ubicación, si la persona la permite;
 * los dos se pueden cambiar y se recuerdan. Filtran los comercios del Inicio.
 */
class UserPlace private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("ventas365_place", Context.MODE_PRIVATE)
    private var countryChosen = prefs.contains(COUNTRY_KEY)
    private var cityChosen = prefs.getBoolean(CITY_CHOSEN_KEY, false)

    var countryIso by mutableStateOf(prefs.getString(COUNTRY_KEY, null) ?: regionCountry())
        private set
    var city by mutableStateOf(if (cityChosen) prefs.getString(CITY_KEY, null) else null)
        private set
    var detectedCity by mutableStateOf<String?>(null)
        private set

    val countryName: String get() = DialCountry.all.firstOrNull { it.iso2 == countryIso }?.name ?: countryIso
    val flag: String get() = flagEmoji(countryIso)

    private fun regionCountry(): String {
        val code = Locale.getDefault().country.uppercase()
        return if (DialCountry.all.any { it.iso2 == code }) code else "CO"
    }

    fun chooseCountry(iso: String) {
        if (iso == countryIso && countryChosen) return
        countryIso = iso
        countryChosen = true
        prefs.edit().putString(COUNTRY_KEY, iso).apply()
        chooseCity(null)
    }

    fun chooseCity(name: String?) {
        city = name
        cityChosen = true
        prefs.edit().putBoolean(CITY_CHOSEN_KEY, true).putString(CITY_KEY, name).apply()
    }

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Detecta país y ciudad con la última ubicación conocida (sin pedir el permiso aquí). */
    @SuppressLint("MissingPermission")
    suspend fun detect() {
        if (!hasLocationPermission()) return
        val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val location = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time } ?: return
        val address = withContext(Dispatchers.IO) {
            runCatching {
                @Suppress("DEPRECATION")
                Geocoder(appContext, Locale.forLanguageTag("es")).getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
            }.getOrNull()
        } ?: return
        apply(address.countryCode, address.locality ?: address.subAdminArea)
    }

    private fun apply(country: String?, detected: String?) {
        if (country != null && !countryChosen && DialCountry.all.any { it.iso2 == country }) countryIso = country
        if (country == null || country == countryIso) detectedCity = detected
        if (!cityChosen && detected != null && (country == null || country == countryIso)) city = detected
    }

    companion object {
        @Volatile private var instance: UserPlace? = null

        /** Uno solo para toda la app: el inicio y el Market comparten país y ciudad. */
        fun get(context: Context): UserPlace = instance ?: synchronized(this) { instance ?: UserPlace(context).also { instance = it } }

        private const val COUNTRY_KEY = "country"
        private const val CITY_KEY = "city"
        private const val CITY_CHOSEN_KEY = "cityChosen"
    }
}

/** "Bogotá D.C." y "bogota" son la misma ciudad. */
fun normalizedCity(value: String?): String =
    Normalizer.normalize(value.orEmpty(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase(Locale.ROOT)
        .replace("d.c.", "").replace(".", " ").trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

