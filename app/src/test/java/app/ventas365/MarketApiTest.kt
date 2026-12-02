package app.ventas365

import app.ventas365.data.Supabase
import app.ventas365.market.MarketApi
import app.ventas365.market.Money
import app.ventas365.market.fold
import app.ventas365.market.titleCase
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas contra el Supabase real (solo lectura): que cada respuesta se lea
 * con los modelos de la app, igual que en iOS.
 */
class MarketApiTest {
    @Test
    fun camelizeConvierteSnakeCase() {
        val element = Supabase.camelize(Supabase.json.parseToJsonElement("""{"store_id":"1","nested":[{"unit_price":2}],"storeName":"x"}"""))
        assertEquals("""{"storeId":"1","nested":[{"unitPrice":2}],"storeName":"x"}""", element.toString())
    }

    @Test
    fun formatosDeTexto() {
        assertEquals("cafe los alpes", fold("  CAFÉ Los Alpes "))
        assertEquals("Café Los Alpes", "CAFÉ LOS ALPES".titleCase())
        assertTrue(Money.format(12000.0, "COP").contains("12.000"))
    }

    @Test
    fun inicioDelMarket() = runBlocking {
        val stores = MarketApi.stores()
        println("tiendas: ${stores.size} → ${stores.take(3).map { it.displayName }}")
        assertTrue(stores.isNotEmpty())
        val ids = stores.map { it.storeId }
        val categories = MarketApi.categories(ids)
        println("categorías: ${categories.take(5).map { "${it.name}(${it.storeCount})" }}")
        val open = MarketApi.openStates()
        println("abiertas: ${open.count { it.value }} de ${open.size}")
        val discounts = MarketApi.discounted(stores, 10)
        println("descuentos: ${discounts.size}")
        val trending = MarketApi.mostSearched(10)
        val favorites = MarketApi.topFavorites(10)
        println("favoritos: ${favorites.size}")
        println("más buscados: ${trending.size}")
    }

    @Test
    fun tiendaYProductos() = runBlocking {
        val store = MarketApi.stores().first()
        val products = MarketApi.products(store.storeId)
        println("${store.displayName}: ${products.size} productos, horario ${store.businessHours?.size ?: 0} días")
        products.firstOrNull()?.let { product ->
            val ingredients = MarketApi.ingredients(store.storeId, product.code)
            val addons = MarketApi.addons(store.storeId, product.code)
            println("${product.description}: ${ingredients.size} ingredientes, ${addons.size} adicionales")
        }
        val rating = MarketApi.ratingSummary(store.storeId)
        println("calificación ${rating.average} (${rating.count})")
        val qr = MarketApi.enabledQrMethods(store.storeId)
        val codes = MarketApi.countryPaymentCodes(store.countryIso ?: "CO")
        println("pagos país: $codes, QR tienda: $qr")
    }

    @Test
    fun funcionesDelServidorResponden() = runBlocking {
        // Sesión inválida: la función responde valid=false (no rompe la lectura).
        @kotlinx.serialization.Serializable
        data class SessionResponse(val valid: Boolean = false)
        val session = Supabase.invoke<SessionResponse>("market-customer-session", buildJsonObject { put("token", "00000000-0000-0000-0000-000000000000") })
        println("sesión falsa válida: ${session.valid}")
        assertEquals(false, session.valid)
    }

    @Test
    fun domiciliarioCredencialesIncorrectas() = runBlocking {
        val result = Supabase.rpcRaw(
            "courier_login",
            buildJsonObject {
                put("p_identifier", "nadie-existe@example.com")
                put("p_password", "incorrecta")
                put("p_country_iso", "CO")
            },
        )
        val message = result.exceptionOrNull()?.message
        println("courier_login con datos falsos → $message")
        assertTrue(message?.startsWith("CREDENCIALES") == true)
    }
}
