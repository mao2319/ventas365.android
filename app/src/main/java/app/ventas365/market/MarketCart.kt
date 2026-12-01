package app.ventas365.market

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.ventas365.data.Supabase
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.util.UUID

/** Renglón del carrito de una tienda (mismos datos que `SaleItem` del sitio). */
@Serializable
data class CartLine(
    val code: String,
    val description: String,
    val unitPrice: Double,
    val quantity: Int,
    val imageUrl: String? = null,
    val stock: Int? = null,
    /** Ingredientes que el cliente pidió quitar. */
    val excluded: List<String>? = null,
    /** Renglón de un adicional: el plato del que es adicional. */
    val addonOf: String? = null,
) {
    /** El mismo producto con y sin cebolla son renglones distintos. */
    val id: String get() = lineId(code, excluded.orEmpty(), addonOf)
    val subtotal: Double get() = unitPrice * quantity

    /** Lo que ve la cocina y el cliente: "cebolla, tomate". */
    val exclusionNote: String? get() = excluded?.takeIf { it.isNotEmpty() }?.joinToString(", ")

    companion object {
        fun lineId(code: String, excluded: List<String>, addonOf: String? = null): String {
            val base = if (excluded.isEmpty()) code else code + "|" + excluded.map { it.lowercase() }.sorted().joinToString(",")
            return addonOf?.let { "$base+$it" } ?: base
        }
    }
}

/** Carrito de una tienda: el Market arma un pedido por tienda. */
@Serializable
data class StoreCart(
    val storeId: String,
    val storeName: String,
    val currency: String? = null,
    val lines: List<CartLine>,
) {
    val itemCount: Int get() = lines.sumOf { it.quantity }
    val total: Double get() = lines.sumOf { it.subtotal }
}

/**
 * Carritos del Market en el dispositivo, un pedido por tienda. Se guardan
 * localmente (como en el sitio y en iOS) para retomarlos al volver a abrir la app.
 */
class MarketCart(context: Context) {
    private val prefs = context.getSharedPreferences("ventas365_market", Context.MODE_PRIVATE)
    private val serializer = ListSerializer(StoreCart.serializer())

    var carts by mutableStateOf(load())
        private set

    val itemCount: Int get() = carts.sumOf { it.itemCount }

    /** Unidades de un producto en el carrito, con o sin exclusiones. */
    fun quantity(storeId: String, code: String): Int =
        carts.firstOrNull { it.storeId == storeId }?.lines?.filter { it.code == code }?.sumOf { it.quantity } ?: 0

    /** "+" de las tarjetas: suma al renglón sin exclusiones. */
    fun add(product: MarketProduct, store: MarketStore) = add(product, store, 1, emptyList())

    /** "−" de las tarjetas: resta primero del renglón sin exclusiones. */
    fun remove(product: MarketProduct, store: MarketStore) {
        val cart = carts.firstOrNull { it.storeId == store.storeId } ?: return
        val lines = cart.lines.filter { it.code == product.code }
        val line = lines.firstOrNull { it.excluded.isNullOrEmpty() } ?: lines.lastOrNull() ?: return
        setQuantity(line.quantity - 1, store.storeId, line.id)
    }

    /** Agrega unidades de un producto, quitando los ingredientes indicados. */
    fun add(product: MarketProduct, store: MarketStore, quantity: Int, excluded: List<String>, addonOf: String? = null) {
        if (quantity <= 0) return
        var room = quantity
        product.stock?.let { stock -> room = minOf(room, maxOf(0, stock - quantity(store.storeId, product.code))) }
        if (room <= 0) return
        val id = CartLine.lineId(product.code, excluded, addonOf)
        val newLine = CartLine(
            code = product.code,
            description = product.description,
            unitPrice = product.unitPrice,
            quantity = room,
            imageUrl = product.imageUrl,
            stock = product.stock,
            excluded = excluded.ifEmpty { null },
            addonOf = addonOf,
        )
        val existing = carts.firstOrNull { it.storeId == store.storeId }
        carts = if (existing == null) {
            carts + StoreCart(store.storeId, store.displayName, store.currencyCode, listOf(newLine))
        } else {
            carts.map { cart ->
                if (cart.storeId != store.storeId) return@map cart
                val index = cart.lines.indexOfFirst { it.id == id }
                if (index >= 0) {
                    cart.copy(lines = cart.lines.mapIndexed { i, line -> if (i == index) line.copy(quantity = line.quantity + room) else line })
                } else {
                    cart.copy(lines = cart.lines + newLine)
                }
            }
        }
        save()
    }

    /** Cambia la cantidad de un renglón (Carrito y pedido); 0 lo quita. */
    fun setQuantity(quantity: Int, storeId: String, lineId: String) {
        val cart = carts.firstOrNull { it.storeId == storeId } ?: return
        val current = cart.lines.firstOrNull { it.id == lineId } ?: return
        var amount = maxOf(0, quantity)
        current.stock?.let { stock ->
            val others = cart.lines.filter { it.code == current.code && it.id != lineId }.sumOf { it.quantity }
            amount = minOf(amount, maxOf(0, stock - others))
        }
        val lines = if (amount == 0) cart.lines.filter { it.id != lineId } else cart.lines.map { if (it.id == lineId) it.copy(quantity = amount) else it }
        carts = if (lines.isEmpty()) carts.filter { it.storeId != storeId } else carts.map { if (it.storeId == storeId) it.copy(lines = lines) else it }
        save()
    }

    /** Cambia los ingredientes quitados de un renglón; si ya hay uno igual, se suman. */
    fun setExcluded(excluded: List<String>, storeId: String, lineId: String) {
        val cart = carts.firstOrNull { it.storeId == storeId } ?: return
        val line = cart.lines.firstOrNull { it.id == lineId } ?: return
        val updated = line.copy(excluded = excluded.ifEmpty { null })
        if (updated.id == lineId) return
        val other = cart.lines.firstOrNull { it.id == updated.id }
        val lines = if (other != null) {
            cart.lines.filter { it.id != lineId }.map { if (it.id == other.id) it.copy(quantity = it.quantity + line.quantity) else it }
        } else {
            cart.lines.map { if (it.id == lineId) updated else it }
        }
        carts = carts.map { if (it.storeId == storeId) it.copy(lines = lines) else it }
        save()
    }

    /** "Repetir pedido": vuelve a poner en el carrito los productos de una compra. */
    fun repeatPurchase(storeId: String, storeName: String, items: List<CartLine>) {
        if (items.isEmpty()) return
        val existing = carts.firstOrNull { it.storeId == storeId }
        carts = if (existing == null) {
            carts + StoreCart(storeId, storeName, null, items)
        } else {
            carts.map { cart ->
                if (cart.storeId != storeId) return@map cart
                var lines = cart.lines
                items.forEach { item ->
                    lines = if (lines.any { it.id == item.id }) {
                        lines.map { if (it.id == item.id) it.copy(quantity = it.quantity + item.quantity) else it }
                    } else {
                        lines + item
                    }
                }
                cart.copy(lines = lines)
            }
        }
        save()
    }

    fun clear(storeId: String) {
        carts = carts.filter { it.storeId != storeId }
        save()
    }

    private fun load(): List<StoreCart> = runCatching {
        prefs.getString(KEY, null)?.let { Supabase.json.decodeFromString(serializer, it) }
    }.getOrNull().orEmpty()

    private fun save() {
        prefs.edit().putString(KEY, Supabase.json.encodeToString(serializer, carts)).apply()
    }

    private companion object {
        const val KEY = "market-carts"
    }
}

/** Id anónimo del dispositivo: con él se guardan los favoritos de quien aún no inició sesión. */
object MarketDevice {
    fun anonId(context: Context): String {
        val prefs = context.getSharedPreferences("ventas365_market", Context.MODE_PRIVATE)
        prefs.getString("market-anon-id", null)?.let { return it }
        val id = UUID.randomUUID().toString().lowercase()
        prefs.edit().putString("market-anon-id", id).apply()
        return id
    }
}
