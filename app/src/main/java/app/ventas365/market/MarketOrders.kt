package app.ventas365.market

import app.ventas365.AppLanguage
import app.ventas365.data.Supabase
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

enum class OrderType(val raw: String) { PICKUP("llevar"), DELIVERY("domicilio") }

enum class PaymentMethodKind(val raw: String) {
    CASH("EFECTIVO"),
    CREDIT_CARD("TARJETA_CREDITO"),
    DEBIT_CARD("TARJETA_DEBITO"),
    NEQUI("NEQUI"),
    DAVIPLATA("DAVIPLATA"),
    LLAVE("LLAVE_BREB"),
    ;

    val isQr get() = this == NEQUI || this == DAVIPLATA || this == LLAVE

    fun label(language: AppLanguage): String = when (this) {
        CASH -> if (language == AppLanguage.ES) "Efectivo" else "Cash"
        CREDIT_CARD -> if (language == AppLanguage.ES) "Tarjeta de crédito" else "Credit card"
        DEBIT_CARD -> if (language == AppLanguage.ES) "Tarjeta débito" else "Debit card"
        NEQUI -> "Nequi"
        DAVIPLATA -> "Daviplata"
        LLAVE -> "Llave Bre-B"
    }

    companion object {
        fun from(raw: String?) = entries.firstOrNull { it.raw == raw }

        /** Formas de pago del pedido: las del país (admin) y, las QR, solo si la tienda las configuró. */
        fun available(countryIso: String?, enabledQr: Set<String>, allowed: List<String>?): List<PaymentMethodKind> {
            val qrOk: (PaymentMethodKind) -> Boolean = { !it.isQr || it.raw in enabledQr }
            if (allowed != null) return allowed.mapNotNull { from(it) }.filter(qrOk)
            val colombia = (countryIso ?: "CO") == "CO"
            return entries.filter { !it.isQr || (colombia && it.raw in enabledQr) }
        }
    }
}

@Serializable
data class SavedAddress(
    val id: String,
    val label: String = "",
    val address: String,
    val city: String = "",
    val department: String = "",
    val isDefault: Boolean = false,
)

@Serializable
data class PlacedItem(val code: String, val description: String, val unitPrice: Double, val quantity: Int, val imageUrl: String? = null)

@Serializable
data class PlacedOrder(
    val id: String,
    val orderNumber: Int? = null,
    val savedAt: String = "",
    val orderType: String = "",
    val requestedPaymentMethod: String = "",
    val total: Double = 0.0,
    val items: List<PlacedItem> = emptyList(),
    val pickupCode: String? = null,
    val scheduledFor: String? = null,
) {
    val numberLabel: String get() = orderNumber?.let { "#%04d".format(it) } ?: ""
}

@Serializable
data class PlaceOrderResponse(val success: Boolean? = null, val error: String? = null, val code: String? = null, val order: PlacedOrder? = null)

// ---------- Mis pedidos ----------

@Serializable
data class PurchaseItem(val code: String? = null, val description: String, val unitPrice: Double, val quantity: Int, val imageUrl: String? = null)

@Serializable
data class PurchaseCourier(val name: String? = null, val phone: String? = null, val vehicle: String? = null, val photoUrl: String? = null)

@Serializable
data class GeoPoint(val lat: Double, val lng: Double, val at: String? = null)

@Serializable
data class DeliveryDestination(val address: String = "", val city: String? = null, val lat: Double? = null, val lng: Double? = null)

@Serializable
data class DeliveryRating(val stars: Int, val comment: String? = null)

@Serializable
data class PurchaseDelivery(
    val id: String? = null,
    val status: String? = null,
    val deliveredAt: String? = null,
    val courierName: String? = null,
    val courierPhone: String? = null,
    val courierPhotoUrl: String? = null,
    val vehicle: String? = null,
    val dispatchedAt: String? = null,
    val pickedUpAt: String? = null,
    val courierLocation: GeoPoint? = null,
    val proofNote: String? = null,
    val rating: DeliveryRating? = null,
    val destination: DeliveryDestination? = null,
    val courierMessages: Int? = null,
    val deliveryCode: String? = null,
    val marketCourier: Boolean? = null,
    val modality: String? = null,
)

@Serializable
data class PurchaseCancellation(
    val id: String,
    val status: String,
    val reason: String = "",
    val stage: String? = null,
    val requestedAt: String? = null,
    val resolvedAt: String? = null,
    val storeNote: String? = null,
    val seen: Boolean? = null,
) {
    val isPending get() = status == "solicitada"
    val isCancelled get() = status == "cancelado"
    val isRejected get() = status == "rechazada"
}

enum class PurchaseStage { SENT, ACCEPTED, PREPARING, READY, ON_THE_WAY, DELIVERED, COMPLETED, CANCELLED }

@Serializable
data class CustomerPurchase(
    val kind: String,
    val id: String,
    val storeId: String,
    val storeName: String = "",
    val storeLogoUrl: String? = null,
    val date: String = "",
    val orderNumber: Int? = null,
    val orderType: String? = null,
    val paymentMethod: String? = null,
    val total: Double = 0.0,
    val items: List<PurchaseItem> = emptyList(),
    val acceptedAt: String? = null,
    val preparingAt: String? = null,
    val readyAt: String? = null,
    val courier: PurchaseCourier? = null,
    val storeLocation: GeoPoint? = null,
    val delivery: PurchaseDelivery? = null,
    val cancellation: PurchaseCancellation? = null,
    val statusKey: String? = null,
    val courierLocation: GeoPoint? = null,
    val destination: DeliveryDestination? = null,
    val chatMessages: Int? = null,
    val pickupCode: String? = null,
    val scheduledFor: String? = null,
) {
    val numberLabel: String get() = orderNumber?.let { "#%04d".format(it) } ?: ""

    /** Pedido aún pendiente de entrega o de que la tienda lo facture. */
    val isActive: Boolean
        get() {
            if (kind == "cancelado") return false
            if (kind == "pedido") return true
            val status = delivery?.status ?: return false
            return status != "entregado" && status != "cancelado"
        }

    val stage: PurchaseStage
        get() {
            if (kind == "cancelado" || cancellation?.isCancelled == true) return PurchaseStage.CANCELLED
            if (kind == "venta") {
                return when (delivery?.status) {
                    "entregado" -> PurchaseStage.DELIVERED
                    "en_camino" -> PurchaseStage.ON_THE_WAY
                    null -> PurchaseStage.COMPLETED
                    else -> PurchaseStage.READY
                }
            }
            if (readyAt != null) return PurchaseStage.READY
            if (preparingAt != null) return PurchaseStage.PREPARING
            if (acceptedAt != null) return PurchaseStage.ACCEPTED
            return PurchaseStage.SENT
        }

    /** Se puede cancelar mientras siga en curso y no haya una solicitud abierta. */
    val canCancel: Boolean
        get() {
            if (!isActive || cancellation?.isPending == true) return false
            if (kind == "pedido") return true
            val status = delivery?.status ?: return false
            return kind == "venta" && status in setOf("pendiente", "en_preparacion", "listo", "en_camino", "novedad")
        }

    /** Recién enviado: la tienda aún no lo acepta, así que se cancela de una vez. */
    val cancelsImmediately: Boolean get() = kind == "pedido" && stage == PurchaseStage.SENT

    val photo: String? get() = items.firstOrNull { !it.imageUrl.isNullOrBlank() && !it.imageUrl.startsWith("data:") }?.imageUrl
}

@Serializable
data class PurchasesResponse(val success: Boolean? = null, val purchases: List<CustomerPurchase>? = null, val error: String? = null)

@Serializable
data class CancelOrderResponse(val success: Boolean? = null, val error: String? = null, val immediate: Boolean? = null)

@Serializable
private data class AddressesResponse(val success: Boolean? = null, val addresses: List<SavedAddress>? = null, val error: String? = null, val field: String? = null)

/** Llamadas del pedido y de "Mis pedidos" (funciones del servidor, como en iOS). */
object OrdersApi {
    suspend fun placeOrder(
        token: String,
        storeId: String,
        lines: List<CartLine>,
        orderType: OrderType,
        paymentMethod: PaymentMethodKind,
        city: String?,
        address: String?,
        addressComplement: String?,
        receiverName: String?,
        receiverDocument: String?,
        receiverPhone: String?,
        scheduledFor: String?,
    ): PlaceOrderResponse = Supabase.invoke(
        "market-place-order",
        buildJsonObject {
            put("token", token)
            put("storeId", storeId)
            put(
                "items",
                buildJsonArray {
                    lines.forEach { line ->
                        add(
                            buildJsonObject {
                                put("code", line.code)
                                put("quantity", line.quantity)
                                line.excluded?.let { excluded -> put("excluded", buildJsonArray { excluded.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } }) }
                                line.addonOf?.let { put("addonOf", it) }
                            },
                        )
                    }
                },
            )
            put("orderType", orderType.raw)
            put("requestedPaymentMethod", paymentMethod.raw)
            city?.let { put("city", it) }
            address?.let { put("address", it) }
            addressComplement?.let { put("addressComplement", it) }
            receiverName?.let { put("receiverName", it) }
            receiverDocument?.let { put("receiverDocumentNumber", it) }
            receiverPhone?.let { put("receiverPhone", it) }
            scheduledFor?.let { put("scheduledFor", it) }
        },
    )

    suspend fun addresses(token: String): List<SavedAddress> = runCatching {
        Supabase.invoke<AddressesResponse>("market-customer-addresses", buildJsonObject { put("action", "list"); put("token", token) }).addresses.orEmpty()
    }.getOrDefault(emptyList())

    /** Crea (sin id) o edita una dirección. Devuelve el error, o null si se guardó. */
    suspend fun saveAddress(token: String, id: String?, label: String, address: String, city: String, department: String, isDefault: Boolean): String? =
        runCatching {
            val response = Supabase.invoke<AddressesResponse>(
                "market-customer-addresses",
                buildJsonObject {
                    put("action", "save")
                    put("token", token)
                    id?.let { put("id", it) }
                    put("label", label)
                    put("address", address)
                    put("city", city)
                    put("department", department)
                    put("isDefault", isDefault)
                },
            )
            if (response.success == true) null else response.error ?: "error"
        }.getOrDefault("network")

    suspend fun deleteAddress(token: String, id: String): Boolean = runCatching {
        Supabase.invoke<AddressesResponse>("market-customer-addresses", buildJsonObject { put("action", "delete"); put("token", token); put("id", id) }).success == true
    }.getOrDefault(false)

    /** Pedidos y compras del cliente en todas las tiendas (también los cancelados). */
    suspend fun purchases(token: String): List<CustomerPurchase> {
        val response = Supabase.invoke<PurchasesResponse>(
            "market-customer-purchases",
            buildJsonObject { put("token", token); put("includeCancelled", true) },
        )
        if (response.success != true) throw IllegalStateException(response.error ?: "purchases")
        return response.purchases.orEmpty()
    }

    suspend fun cancelOrder(token: String, kind: String, id: String, reason: String): CancelOrderResponse = Supabase.invoke(
        "market-order-cancellations",
        buildJsonObject {
            put("action", "cancel")
            put("token", token)
            put("kind", kind)
            put("id", id)
            put("reason", reason)
        },
    )
}

/** Fechas ISO del servidor en formato corto y local. */
object OrderDate {
    fun parse(iso: String?): OffsetDateTime? = iso?.let { runCatching { OffsetDateTime.parse(it) }.getOrNull() }

    fun short(iso: String?, language: AppLanguage): String {
        val date = parse(iso) ?: return ""
        val locale = if (language == AppLanguage.ES) Locale.forLanguageTag("es-CO") else Locale.US
        return date.atZoneSameInstant(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale))
    }

    fun nowIso(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(java.util.Date())
}
