package app.ventas365

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Idiomas de la app. El sitio decide el suyo por la dirección: lo que va bajo
 * /en está en inglés y el resto en español, así que aquí cada idioma lleva el
 * prefijo con el que se abren sus páginas.
 */
enum class AppLanguage(val code: String, val label: String, val urlPrefix: String) {
    ES("es", "Español", ""),
    EN("en", "English", "/en"),
    ;

    companion object {
        fun fromCode(code: String?): AppLanguage? = entries.firstOrNull { it.code == code }

        /** Idioma de una página del sitio, según su ruta. */
        fun fromPath(path: String?): AppLanguage =
            if (path == EN.urlPrefix || path?.startsWith("${EN.urlPrefix}/") == true) EN else ES
    }
}

/**
 * Idioma elegido por la persona. La primera vez sale del idioma del teléfono
 * (español si está en español, inglés en cualquier otro caso) y después se
 * recuerda lo que elija, aquí en el inicio o en el encabezado del sitio.
 */
class LanguageStore(context: Context) {
    private val prefs = context.getSharedPreferences("ventas365", Context.MODE_PRIVATE)

    var current by mutableStateOf(
        AppLanguage.fromCode(prefs.getString(KEY, null))
            ?: if (Locale.getDefault().language == "es") AppLanguage.ES else AppLanguage.EN,
    )
        private set

    fun select(language: AppLanguage) {
        if (language == current) return
        current = language
        prefs.edit().putString(KEY, language.code).apply()
    }

    private companion object {
        const val KEY = "idioma"
    }
}

/** Textos de las pantallas propias de la app (el resto lo trae el sitio). */
data class AppStrings(
    val tagline: String,
    val question: String,
    val marketDescription: String,
    val businessTitle: String,
    val businessDescription: String,
    val couriersTitle: String,
    val couriersDescription: String,
    val open: String,
    val language: String,
    val offlineTitle: String,
    val offlineBody: String,
    val retry: String,
    val backHome: String,
)

val AppLanguage.strings: AppStrings
    get() = when (this) {
        AppLanguage.ES -> AppStrings(
            tagline = "Abierto todos los días del año",
            question = "¿Qué quieres hacer hoy?",
            marketDescription = "Compra en las tiendas cerca de ti y pide a domicilio o para recoger.",
            businessTitle = "Negocios",
            businessDescription = "Administra tu tienda: ventas, inventario, caja y pedidos.",
            couriersTitle = "Domicilios",
            couriersDescription = "Reparte pedidos de las tiendas del Market y gana por cada entrega.",
            open = "Abrir",
            language = "Idioma",
            offlineTitle = "No pudimos conectarnos",
            offlineBody = "Revisa tu conexión a internet e inténtalo de nuevo.",
            retry = "Reintentar",
            backHome = "Volver al inicio",
        )
        AppLanguage.EN -> AppStrings(
            tagline = "Open every day of the year",
            question = "What would you like to do today?",
            marketDescription = "Shop at the stores near you and order for delivery or pickup.",
            businessTitle = "Business",
            businessDescription = "Manage your store: sales, inventory, cash and orders.",
            couriersTitle = "Deliveries",
            couriersDescription = "Deliver orders from Market stores and earn on every drop-off.",
            open = "Open",
            language = "Language",
            offlineTitle = "We couldn't connect",
            offlineBody = "Check your internet connection and try again.",
            retry = "Try again",
            backHome = "Back to home",
        )
    }
