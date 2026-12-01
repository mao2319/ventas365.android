package app.ventas365.market

import kotlinx.serialization.Serializable
import java.net.URLEncoder
import java.text.Normalizer
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.roundToInt

/** Una tienda del Market (tabla stores). Mismos campos que la app iOS. */
@Serializable
data class MarketStore(
    val storeId: String,
    val name: String,
    val logoUrl: String? = null,
    val coverUrl: String? = null,
    val department: String? = null,
    val city: String? = null,
    val address: String? = null,
    val phoneNumber: String? = null,
    val countryIso: String? = null,
    val currencyCode: String? = null,
    val deliveryTimeMin: Int? = null,
    val deliveryTimeMax: Int? = null,
    val deliveryCost: Double? = null,
    val minimumOrder: Double? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val phoneCountryIso: String? = null,
    val instagramHandle: String? = null,
    val instagramUrl: String? = null,
    val addressForMap: String? = null,
    val businessHours: List<DayHours?>? = null,
) {
    val id: String get() = storeId

    /** Dirección para mostrar y para buscar en el mapa. */
    val fullAddress: String get() = listOfNotNull(address, city).filter { it.isNotBlank() }.joinToString(", ")

    val hasGps: Boolean get() = latitude != null && longitude != null

    /** Enlace público del perfil de la tienda en el sitio. */
    val shareUrl: String get() = "https://ventas365.app/tiendas/$storeId"

    /** "Bogotá" o "Bogotá, Cundinamarca". */
    val place: String get() = listOfNotNull(city, department).filter { it.isNotBlank() }.joinToString(", ")

    /** El nombre se guarda en mayúsculas: se muestra como título. */
    val displayName: String get() = name.titleCase()
}

/** Horario de un día (la tienda guarda 7 posiciones, 0 = domingo). */
@Serializable
data class DayHours(val closed: Boolean? = null, val open: String? = null, val close: String? = null)

@Serializable
data class MarketProduct(
    val code: String,
    val description: String,
    val unitPrice: Double,
    val compareAtPrice: Double? = null,
    val stock: Int? = null,
    val imageUrl: String? = null,
    val category: String? = null,
    val brand: String? = null,
    /** Solo se vende como adicional de otro plato (no se muestra suelto). */
    val addonOnly: Boolean? = null,
    /** Se ofrece como adicional con cualquier plato. */
    val offerAsAddon: Boolean? = null,
    /** Solo viene en las consultas entre varias tiendas. */
    val storeId: String? = null,
) {
    val id: String get() = storeId?.let { "$it-$code" } ?: code

    val categoryName: String get() = category?.trim().orEmpty().let { if (it.isEmpty()) "" else it.titleCase() }

    /** Porcentaje de descuento si tiene precio de comparación mayor. */
    val discountPercent: Int?
        get() {
            val compare = compareAtPrice ?: return null
            if (compare <= unitPrice || compare <= 0) return null
            return ((compare - unitPrice) / compare * 100).roundToInt()
        }
}

object Money {
    /** Precio en la moneda de la tienda, sin decimales si es entero o con dos. */
    fun format(value: Double, currency: String? = null): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO"))
        runCatching { formatter.currency = Currency.getInstance(currency?.takeIf { it.isNotBlank() } ?: "COP") }
        val whole = value.roundToInt().toDouble() == value
        formatter.maximumFractionDigits = if (whole) 0 else 2
        formatter.minimumFractionDigits = if (whole) 0 else 2
        return formatter.format(value).replace(' ', ' ')
    }
}

data class MarketCategory(val name: String, val storeCount: Int, val imageUrl: String?) {
    val id: String get() = name
    val displayName: String get() = name.titleCase()

    /** Ilustración 3D (Fluent Emoji, MIT) según el nombre; null si ninguna regla coincide. */
    val illustrationUrl: String?
        get() {
            val key = fold(name) + " "
            val emoji = CATEGORY_EMOJI.firstOrNull { (words, _) -> words.any { key.contains(it) } }?.second ?: return null
            return fluentUrl(emoji)
        }
}

data class MarketRating(val average: Double, val count: Int)

/** Fila de "Los más buscados" (respuesta de `top_searched_products`). */
@Serializable
data class MostSearchedProduct(
    val storeId: String,
    val productCode: String,
    val description: String,
    val unitPrice: Double,
    val compareAtPrice: Double? = null,
    val imageUrl: String? = null,
    val storeName: String = "",
    val searchCount: Int = 0,
) {
    val id: String get() = "$storeId-$productCode"

    /** Como producto de catálogo, para reutilizar tarjetas y detalle. */
    val asProduct: MarketProduct
        get() = MarketProduct(
            code = productCode,
            description = description,
            unitPrice = unitPrice,
            compareAtPrice = compareAtPrice,
            imageUrl = imageUrl,
            storeId = storeId,
        )
}

/** Texto sin tildes ni mayúsculas, para comparar nombres. */
fun fold(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase(Locale.ROOT).trim()

/** "CAFÉ LOS ALPES" → "Café Los Alpes" (como `capitalized` de Swift). */
fun String.titleCase(): String =
    lowercase().split(' ').joinToString(" ") { word -> word.replaceFirstChar { it.titlecase() } }

/** Ilustración 3D de Microsoft Fluent Emoji por nombre ("Hot beverage"). */
fun fluentUrl(emoji: String): String {
    val file = emoji.lowercase().replace(" ", "_")
    val folder = URLEncoder.encode(emoji, "UTF-8").replace("+", "%20")
    return "https://cdn.jsdelivr.net/gh/microsoft/fluentui-emoji@main/assets/$folder/3D/${file}_3d.png"
}

private val CATEGORY_EMOJI: List<Pair<List<String>, String>> = listOf(
    listOf("adicional") to "Plus",
    listOf("bateria", "pila ") to "Battery",
    listOf("cafe", "te ", "infusion") to "Hot beverage",
    listOf("cerveza", "licor") to "Beer mug",
    listOf("vino") to "Wine glass",
    listOf("bebida", "gaseosa", "jugo", "agua", "refresco") to "Cup with straw",
    listOf("pizza") to "Pizza",
    listOf("hamburguesa", "comida rapida", "perro caliente", "sandwich") to "Hamburger",
    listOf("helado") to "Soft ice cream",
    listOf("panader", "pan ", "croissant") to "Bread",
    listOf("postre", "torta", "dulce", "pastel", "galleta", "reposter") to "Shortcake",
    listOf("fruta") to "Red apple",
    listOf("verdura", "vegetal", "organic", "fruver") to "Leafy green",
    listOf("pollo", "ave") to "Poultry leg",
    listOf("carne", "pescado", "marisco", "embutido", "cerdo", "res ") to "Cut of meat",
    listOf("lacteo", "queso", "leche", "yogur") to "Cheese wedge",
    listOf("snack", "mecato", "chocolate", "confite", "papas") to "Popcorn",
    listOf("aseo", "limpieza", "hogar") to "Sponge",
    listOf("farmacia", "droga", "salud", "medic") to "Pill",
    listOf("belleza", "cuidado", "higiene", "cosmet") to "Lotion bottle",
    listOf("mascota", "gato") to "Paw prints",
    listOf("bebe", "nino", "infantil", "juguete") to "Teddy bear",
    listOf("ropa", "moda", "calzado", "zapato", "accesorio") to "T-shirt",
    listOf("tecnolog", "electr", "celular", "computo") to "Laptop",
    listOf("ferreter", "herramienta", "construccion") to "Hammer and wrench",
    listOf("papeler", "oficina", "libro", "escolar") to "Pencil",
    listOf("deporte", "gimnasio", "fitness") to "Soccer ball",
    listOf("flor", "jardin") to "Bouquet",
    listOf("regalo", "detalle") to "Wrapped gift",
    listOf("arroz", "granos") to "Cooked rice",
    listOf("comida", "almuerzo", "desayuno", "cena", "restaurante", "plato", "menu", "corrientazo") to "Fork and knife with plate",
    listOf("abarrote", "mercado", "supermercado", "despensa", "minimercado", "tienda") to "Shopping cart",
)
