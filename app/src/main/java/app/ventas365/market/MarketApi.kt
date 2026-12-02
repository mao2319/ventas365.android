package app.ventas365.market

import app.ventas365.data.Supabase
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Lectura pública del Market (tiendas, productos, categorías, calificaciones)
 * directo desde Supabase, igual que el sitio y la app iOS (MarketAPI.swift).
 */
object MarketApi {
    private const val STORE_COLUMNS =
        "store_id,name,logo_url,cover_url,department,city,address,phone_number,country_iso,currency_code," +
            "delivery_time_min,delivery_time_max,delivery_cost,minimum_order,latitude,longitude,phone_country_iso," +
            "instagram_handle,instagram_url,address_for_map,business_hours"

    private const val AVAILABLE = "(stock.is.null,stock.gt.0)"

    /** Una tienda del Market por su id. */
    suspend fun store(storeId: String): MarketStore? =
        Supabase.get<List<MarketStore>>(
            "stores",
            listOf("select" to STORE_COLUMNS, "store_id" to "eq.$storeId", "market_enabled" to "eq.true"),
        ).firstOrNull()

    /** Tiendas visibles en el Market (con ciudad y visibilidad activada). */
    suspend fun stores(): List<MarketStore> =
        Supabase.get(
            "stores",
            listOf(
                "select" to STORE_COLUMNS,
                "city" to "not.is.null",
                "city" to "neq.",
                "market_enabled" to "eq.true",
                "order" to "name",
            ),
        )

    /** Productos que se pueden comprar: con stock o sin control de stock. */
    suspend fun products(storeId: String): List<MarketProduct> =
        Supabase.get(
            "products",
            listOf(
                "select" to "code,description,unit_price,compare_at_price,stock,image_url,category,brand,addon_only,offer_as_addon",
                "store_id" to "eq.$storeId",
                "or" to AVAILABLE,
                "order" to "category",
                "order" to "description",
            ),
        )

    /** Adicional de un plato: otro producto de la tienda y cuántos se pueden pedir. */
    @Serializable
    data class AddonLink(val addonCode: String, val maxQuantity: Int)

    suspend fun addons(storeId: String, productCode: String): List<AddonLink> = runCatching {
        Supabase.get<List<AddonLink>>(
            "product_addons",
            listOf(
                "select" to "addon_code,max_quantity",
                "store_id" to "eq.$storeId",
                "product_code" to "eq.$productCode",
                "order" to "sort_order",
            ),
        )
    }.getOrDefault(emptyList())

    /** Ingrediente del producto (restaurantes, bares…). */
    @Serializable
    data class Ingredient(val name: String, val amount: String = "")

    suspend fun ingredients(storeId: String, productCode: String): List<Ingredient> = runCatching {
        Supabase.get<List<Ingredient>>(
            "product_ingredients",
            listOf(
                "select" to "name,amount",
                "store_id" to "eq.$storeId",
                "product_code" to "eq.$productCode",
                "order" to "sort_order",
            ),
        )
    }.getOrDefault(emptyList())

    @Serializable
    private data class IngredientCode(val productCode: String)

    /** Códigos de los productos que se pueden personalizar (tienen ingredientes). */
    suspend fun customizableCodes(storeId: String): Set<String> = runCatching {
        Supabase.get<List<IngredientCode>>(
            "product_ingredients",
            listOf("select" to "product_code", "store_id" to "eq.$storeId"),
        ).map { it.productCode }.toSet()
    }.getOrDefault(emptySet())

    // ---------- Estado de las tiendas, categorías y calificaciones ----------

    @Serializable
    private data class OpenRow(val storeId: String, val isOpen: Boolean)

    /** Tiendas abiertas ahora (según su horario), por id de tienda. */
    suspend fun openStates(): Map<String, Boolean> =
        Supabase.rpc<List<OpenRow>>("market_store_open_states").associate { it.storeId to it.isOpen }

    @Serializable
    private data class CategoryRow(val category: String? = null, val storeId: String, val addonOnly: Boolean? = null)

    @Serializable
    private data class NamedImage(val name: String, val imageUrl: String? = null)

    @Serializable
    private data class GlobalImage(val categoryName: String, val imageUrl: String? = null)

    /** Categorías con productos disponibles, las más comunes entre tiendas primero. */
    suspend fun categories(storeIds: List<String>): List<MarketCategory> = coroutineScope {
        if (storeIds.isEmpty()) return@coroutineScope emptyList()
        val rowsTask = async {
            Supabase.get<List<CategoryRow>>(
                "products",
                listOf("select" to "category,store_id,addon_only", "store_id" to Supabase.inList(storeIds), "or" to AVAILABLE),
            )
        }
        val storeImagesTask = async {
            runCatching {
                Supabase.get<List<NamedImage>>(
                    "categories",
                    listOf("select" to "name,image_url", "store_id" to Supabase.inList(storeIds), "image_url" to "not.is.null"),
                )
            }.getOrDefault(emptyList())
        }
        val globalImagesTask = async {
            runCatching {
                Supabase.get<List<GlobalImage>>("global_category_images", listOf("select" to "category_name,image_url"))
            }.getOrDefault(emptyList())
        }
        val rows = rowsTask.await()
        val images = mutableMapOf<String, String>()
        // Los SVG embebidos (data:) no se pueden mostrar como imagen remota.
        storeImagesTask.await().forEach { entry ->
            val url = entry.imageUrl
            if (url != null && !url.startsWith("data:")) images.putIfAbsent(fold(entry.name), url)
        }
        globalImagesTask.await().forEach { entry ->
            val url = entry.imageUrl
            if (url != null && !url.startsWith("data:")) images.putIfAbsent(fold(entry.categoryName), url)
        }
        val storesByCategory = mutableMapOf<String, MutableSet<String>>()
        rows.forEach { row ->
            val name = row.category?.trim().orEmpty()
            if (name.isEmpty()) return@forEach
            // Los adicionales van dentro de cada tienda, no en el Inicio del Market.
            if (row.addonOnly == true || fold(name).startsWith("adicional")) return@forEach
            storesByCategory.getOrPut(name) { mutableSetOf() }.add(row.storeId)
        }
        storesByCategory
            .map { (name, stores) -> MarketCategory(name, stores.size, images[fold(name)]) }
            .sortedWith(compareByDescending<MarketCategory> { it.storeCount }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    @Serializable
    private data class DiscountRow(
        val code: String,
        val description: String,
        val unitPrice: Double,
        val compareAtPrice: Double? = null,
        val imageUrl: String? = null,
        val storeId: String,
        val addonOnly: Boolean? = null,
    )

    /** Productos con descuento de esas tiendas, del mayor descuento al menor. */
    suspend fun discounted(stores: List<MarketStore>, limit: Int = 30): List<MostSearchedProduct> {
        if (stores.isEmpty()) return emptyList()
        val names = stores.associate { it.storeId to it.name }
        val rows = Supabase.get<List<DiscountRow>>(
            "products",
            listOf(
                "select" to "code,description,unit_price,compare_at_price,image_url,store_id,addon_only",
                "store_id" to Supabase.inList(names.keys),
                "compare_at_price" to "not.is.null",
                "or" to AVAILABLE,
                "limit" to "500",
            ),
        )
        return rows
            .filter { it.addonOnly != true && (it.compareAtPrice ?: 0.0) > it.unitPrice }
            .sortedBy { it.unitPrice / (it.compareAtPrice ?: 1.0) }
            .take(limit)
            .map {
                MostSearchedProduct(it.storeId, it.code, it.description, it.unitPrice, it.compareAtPrice, it.imageUrl, names[it.storeId].orEmpty())
            }
    }

    /** Productos disponibles de una categoría en todas las tiendas dadas. */
    suspend fun products(storeIds: List<String>, category: String): List<MarketProduct> {
        if (storeIds.isEmpty()) return emptyList()
        val escaped = category.replace("%", "\\%").replace("_", "\\_")
        return Supabase.get(
            "products",
            listOf(
                "select" to "code,description,unit_price,compare_at_price,stock,image_url,category,brand,store_id",
                "store_id" to Supabase.inList(storeIds),
                "category" to "ilike.$escaped",
                "or" to AVAILABLE,
                "order" to "description",
            ),
        )
    }

    @Serializable
    private data class RatingRow(val rating: Int)

    /** Promedio y cantidad de calificaciones publicadas de una tienda. */
    suspend fun ratingSummary(storeId: String): MarketRating {
        val rows = Supabase.get<List<RatingRow>>(
            "store_ratings",
            listOf("select" to "rating", "store_id" to "eq.$storeId", "published" to "eq.true"),
        )
        if (rows.isEmpty()) return MarketRating(0.0, 0)
        return MarketRating(rows.sumOf { it.rating }.toDouble() / rows.size, rows.size)
    }

    // ---------- Búsqueda y más buscados ----------

    /** Todos los productos disponibles de las tiendas dadas (el buscador filtra en el teléfono). */
    suspend fun allProducts(storeIds: List<String>): List<MarketProduct> {
        if (storeIds.isEmpty()) return emptyList()
        return Supabase.get(
            "products",
            listOf(
                "select" to "code,description,unit_price,compare_at_price,stock,image_url,category,brand,store_id",
                "store_id" to Supabase.inList(storeIds),
                "or" to AVAILABLE,
                "order" to "description",
            ),
        )
    }

    /** Códigos de las formas de pago habilitadas en un país, en orden (null si falla). */
    suspend fun countryPaymentCodes(country: String): List<String>? = runCatching {
        Supabase.rpc<List<String>>("country_payment_codes", buildJsonObject { put("p_country", country) })
    }.getOrNull()

    @Serializable
    private data class PaymentLogoRow(val code: String, val imageUrl: String? = null)

    /** Logo de cada forma de pago que subió el admin (código → URL). */
    suspend fun paymentLogos(): Map<String, String> = runCatching {
        Supabase.get<List<PaymentLogoRow>>("payment_method_catalog", listOf("select" to "code,image_url", "image_url" to "not.is.null"))
            .mapNotNull { row -> row.imageUrl?.let { row.code to it } }
            .toMap()
    }.getOrDefault(emptyMap())

    @Serializable
    private data class TopFavoriteRow(
        val storeId: String,
        val productCode: String,
        val description: String,
        val unitPrice: Double,
        val compareAtPrice: Double? = null,
        val imageUrl: String? = null,
        val storeName: String = "",
        val favoriteCount: Int = 0,
    )

    /** Productos con más favoritos entre todos los clientes. */
    suspend fun topFavorites(limit: Int): List<MostSearchedProduct> =
        Supabase.rpc<List<TopFavoriteRow>>("top_favorite_products", buildJsonObject { put("limit_count", limit) }).map {
            MostSearchedProduct(it.storeId, it.productCode, it.description, it.unitPrice, it.compareAtPrice, it.imageUrl, it.storeName, it.favoriteCount)
        }

    /** Productos con más coincidencias de búsqueda entre todas las tiendas. */
    suspend fun mostSearched(limit: Int): List<MostSearchedProduct> =
        Supabase.rpc("top_searched_products", buildJsonObject { put("limit_count", limit) })

    /** Suma una coincidencia por producto encontrado (alimenta "Más buscados"); si falla, se ignora. */
    suspend fun recordSearchHits(products: List<MarketProduct>, query: String) {
        val rows: JsonArray = buildJsonArray {
            products.forEach { product ->
                val storeId = product.storeId ?: return@forEach
                add(buildJsonObject {
                    put("store_id", storeId)
                    put("product_code", product.code)
                    put("query", query)
                })
            }
        }
        if (rows.isEmpty()) return
        runCatching { Supabase.rest("POST", "product_search_hits", body = rows.toString(), prefer = "return=minimal") }
    }

    @Serializable
    private data class PaymentMethodRow(val method: String, val accountLabel: String? = null, val qrImageUrl: String? = null, val enabled: Boolean = false)

    /** Medios QR que la tienda tiene configurados y activos. */
    suspend fun enabledQrMethods(storeId: String): Set<String> =
        Supabase.get<List<PaymentMethodRow>>(
            "store_payment_methods",
            listOf("select" to "method,account_label,qr_image_url,enabled", "store_id" to "eq.$storeId"),
        ).filter { it.enabled && !(it.accountLabel.isNullOrEmpty() && it.qrImageUrl.isNullOrEmpty()) }
            .map { it.method }
            .toSet()
}
