package app.ventas365

import app.ventas365.market.CartLine
import app.ventas365.market.MarketApi
import app.ventas365.market.SharedCartApi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Pedido compartido contra el Supabase real: se crea y se vuelve a leer. */
class SharedCartApiTest {
    @Test
    fun creaYLeeUnPedidoCompartido() = runBlocking {
        val storeId = "14013655"
        val product = MarketApi.products(storeId).first()
        val line = CartLine(product.code, product.description, product.unitPrice, 2, excluded = listOf("cebolla"))
        val id = SharedCartApi.create(storeId, listOf(line), "Prueba Android", "nota")
        val cart = SharedCartApi.get(id)
        assertNotNull(cart)
        assertEquals(storeId, cart!!.storeId)
        assertEquals(2, cart.items.first().quantity)
        assertEquals(listOf("cebolla"), cart.items.first().excluded)
        assertEquals("Prueba Android", cart.senderName)
        assertNull(SharedCartApi.get("noexiste"))
    }
}
