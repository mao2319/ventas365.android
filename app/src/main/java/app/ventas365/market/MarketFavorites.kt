package app.ventas365.market

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.ventas365.data.Supabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Favoritos del Market (como MarketFavorites de iOS). Con sesión viven en la
 * cuenta (función `market-favorites`); sin sesión se guardan con el id del
 * dispositivo. Al iniciar sesión los del dispositivo pasan a la cuenta.
 */
class MarketFavorites(private val context: Context, private val scope: CoroutineScope) {
    var stores by mutableStateOf<Set<String>>(emptySet())
        private set
    var products by mutableStateOf<Set<String>>(emptySet())
        private set

    private var token: String? = null
    private val anonId by lazy { MarketDevice.anonId(context) }

    fun isFavorite(storeId: String) = storeId in stores

    fun isFavorite(code: String, storeId: String) = key(storeId, code) in products

    /** Carga los favoritos que corresponden a la sesión actual. */
    suspend fun reload(token: String?) {
        this.token = token
        runCatching {
            val snapshot = if (token != null) accountFavorites(token) else deviceFavorites()
            stores = snapshot.first
            products = snapshot.second
        }
        // Sin conexión se conserva lo que ya se mostraba.
    }

    /** Al entrar a la cuenta: pasa los favoritos del dispositivo y recarga. */
    suspend fun attach(token: String) {
        runCatching { invoke(buildJsonObject { put("action", "merge"); put("token", token); put("anonId", anonId) }) }
        reload(token)
    }

    fun toggle(storeId: String) {
        val on = storeId !in stores
        stores = if (on) stores + storeId else stores - storeId
        scope.launch {
            runCatching {
                val current = token
                if (current != null) {
                    setAccount(current, "store", storeId, null, on)
                } else if (on) {
                    Supabase.rest(
                        "POST",
                        "store_favorites",
                        listOf("on_conflict" to "store_id,anon_id"),
                        buildJsonObject { put("store_id", storeId); put("anon_id", anonId) }.toString(),
                        "resolution=ignore-duplicates,return=minimal",
                    )
                } else {
                    Supabase.rest("DELETE", "store_favorites", listOf("store_id" to "eq.$storeId", "anon_id" to "eq.$anonId"))
                }
            }.onFailure { stores = if (on) stores - storeId else stores + storeId }
        }
    }

    fun toggle(code: String, storeId: String) {
        val favoriteKey = key(storeId, code)
        val on = favoriteKey !in products
        products = if (on) products + favoriteKey else products - favoriteKey
        scope.launch {
            runCatching {
                val current = token
                if (current != null) {
                    setAccount(current, "product", storeId, code, on)
                } else if (on) {
                    Supabase.rest(
                        "POST",
                        "product_favorites",
                        listOf("on_conflict" to "store_id,product_code,anon_id"),
                        buildJsonObject { put("store_id", storeId); put("product_code", code); put("anon_id", anonId) }.toString(),
                        "resolution=ignore-duplicates,return=minimal",
                    )
                } else {
                    Supabase.rest(
                        "DELETE",
                        "product_favorites",
                        listOf("store_id" to "eq.$storeId", "product_code" to "eq.$code", "anon_id" to "eq.$anonId"),
                    )
                }
            }.onFailure { products = if (on) products - favoriteKey else products + favoriteKey }
        }
    }

    @Serializable
    private data class FavStoreRow(val storeId: String)

    @Serializable
    private data class FavProductRow(val storeId: String, val productCode: String)

    @Serializable
    private data class FavoritesResponse(val success: Boolean? = null, val stores: List<String>? = null, val products: List<FavProductRow>? = null)

    private suspend fun deviceFavorites(): Pair<Set<String>, Set<String>> = coroutineScope {
        val storeRows = async { Supabase.get<List<FavStoreRow>>("store_favorites", listOf("select" to "store_id", "anon_id" to "eq.$anonId")) }
        val productRows = async {
            Supabase.get<List<FavProductRow>>("product_favorites", listOf("select" to "store_id,product_code", "anon_id" to "eq.$anonId"))
        }
        storeRows.await().map { it.storeId }.toSet() to productRows.await().map { key(it.storeId, it.productCode) }.toSet()
    }

    private suspend fun accountFavorites(token: String): Pair<Set<String>, Set<String>> {
        val response = invoke(buildJsonObject { put("action", "list"); put("token", token) })
        if (response.success != true) throw IllegalStateException("favorites")
        return response.stores.orEmpty().toSet() to response.products.orEmpty().map { key(it.storeId, it.productCode) }.toSet()
    }

    private suspend fun setAccount(token: String, kind: String, storeId: String, code: String?, on: Boolean) {
        val response = invoke(
            buildJsonObject {
                put("action", "toggle")
                put("token", token)
                put("kind", kind)
                put("storeId", storeId)
                code?.let { put("productCode", it) }
                put("on", on)
            },
        )
        if (response.success != true) throw IllegalStateException("favorites")
    }

    private suspend fun invoke(body: kotlinx.serialization.json.JsonObject): FavoritesResponse = Supabase.invoke("market-favorites", body)

    companion object {
        fun key(storeId: String, code: String) = "$storeId|$code"
    }
}
