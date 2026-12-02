package app.ventas365.courier

import android.content.Context
import app.ventas365.AppLanguage
import app.ventas365.BuildConfig
import app.ventas365.ShiftConfig
import app.ventas365.data.ApiException
import app.ventas365.data.Supabase
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

@Serializable
data class Courier(
    val id: String,
    val firstName: String = "",
    val lastName: String = "",
    val documentType: String? = null,
    val documentNumber: String? = null,
    val city: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val vehicleType: String? = null,
    val vehiclePlate: String? = null,
    val vehicleBrand: String? = null,
    val vehicleColor: String? = null,
    val hasDeliveryBag: Boolean? = null,
    val hasPhoto: Boolean? = null,
    val hasDocument: Boolean? = null,
    val status: String? = null,
    val isAvailable: Boolean = false,
) {
    val fullName: String get() = "$firstName $lastName".trim()
    val isSuspended: Boolean get() = status == "suspendido"
}

@Serializable
data class CourierJobStore(
    val id: String,
    val name: String,
    val logoUrl: String? = null,
    val address: String? = null,
    val city: String? = null,
    val phone: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
)

@Serializable
data class CourierJobItem(val description: String, val quantity: Double)

enum class JobPhase { PICKUP, LEAVE, DELIVER }

@Serializable
data class CourierJob(
    val kind: String,
    val id: String,
    val orderNumber: Int? = null,
    val stage: String? = null,
    val createdAt: String? = null,
    val takenAt: String? = null,
    val pickedUpAt: String? = null,
    val total: Double = 0.0,
    val paymentMethod: String? = null,
    val paid: Boolean? = null,
    val deliveryFee: Double? = null,
    val feePayer: String? = null,
    val itemsCount: Double? = null,
    val customerCity: String? = null,
    val address: String? = null,
    val destLat: Double? = null,
    val destLng: Double? = null,
    val store: CourierJobStore,
    val distanceKm: Double? = null,
    val status: String? = null,
    val customerName: String? = null,
    val customerPhone: String? = null,
    val instructions: String? = null,
    val items: List<CourierJobItem>? = null,
    val hasProof: Boolean? = null,
    val customerMessages: Int? = null,
) {
    val numberLabel: String get() = orderNumber?.let { "#%04d".format(it) } ?: ""

    /** Recoger (código de la tienda) → salir (iniciar entrega) → entregar (código del cliente). */
    val phase: JobPhase
        get() = when {
            status == "en_camino" -> JobPhase.DELIVER
            pickedUpAt != null -> JobPhase.LEAVE
            else -> JobPhase.PICKUP
        }

    /** Lo que cobra al entregar: el pedido si no está pagado, más el domicilio si lo paga quien recibe. */
    val cashToCollect: Double?
        get() {
            val order = if (paid == true) 0.0 else if (paid == false || paymentMethod == "EFECTIVO") total else 0.0
            val fee = if (feePayer == "cliente") deliveryFee ?: 0.0 else 0.0
            return (order + fee).takeIf { it > 0 }
        }
}

@Serializable
data class CourierHistoryRow(
    val id: String,
    val orderNumber: Int? = null,
    val storeName: String = "",
    val customerCity: String? = null,
    val deliveredAt: String = "",
    val deliveryFee: Double? = null,
    val feePayer: String? = null,
    val tip: Double? = null,
    val stars: Int? = null,
    val comment: String? = null,
)

@Serializable
data class CourierHistory(
    val today: Int = 0,
    val total: Int = 0,
    val fees: Double = 0.0,
    val tips: Double = 0.0,
    val rating: Double? = null,
    val ratingsCount: Int = 0,
    val rows: List<CourierHistoryRow> = emptyList(),
)

@Serializable
data class CourierChatMessage(
    val id: String,
    val sender: String,
    val senderName: String? = null,
    val body: String? = null,
    val imageUrl: String? = null,
    val isProof: Boolean? = null,
    val createdAt: String = "",
)

@Serializable
private data class ChatResult(val success: Boolean? = null, val error: String? = null, val messages: List<CourierChatMessage>? = null, val sentTo: String? = null)

@Serializable
private data class LoginResult(val token: String, val courier: Courier)

class CourierException(val code: String, override val message: String) : Exception(message)

/** Domicilios nativo (como CourierAPI de iOS): RPC con el token del domiciliario y el chat de la entrega. */
class CourierApi(context: Context, private val language: AppLanguage) {
    private val prefs = context.getSharedPreferences("ventas365_courier_session", Context.MODE_PRIVATE)

    val token: String? get() = prefs.getString(TOKEN_KEY, null)

    private fun saveToken(value: String?) {
        prefs.edit().apply { if (value == null) remove(TOKEN_KEY) else putString(TOKEN_KEY, value) }.apply()
    }

    fun message(code: String): String {
        val es = language == AppLanguage.ES
        return when (code) {
            "CREDENCIALES" -> if (es) "Correo/celular o contraseña incorrectos." else "Wrong email/phone or password."
            "SUSPENDIDO" -> if (es) "Tu cuenta está suspendida. Escríbenos para revisarla." else "Your account is suspended. Contact us to review it."
            "SESION_VENCIDA" -> if (es) "Tu sesión venció. Entra de nuevo." else "Your session expired. Sign in again."
            "LIMITE_PEDIDOS" -> if (es) "Ya tienes 2 pedidos en curso. Entrega uno para tomar otro." else "You already have 2 orders in progress. Deliver one to take another."
            "ENTREGA_SIN_CERRAR" -> if (es) "Tienes una entrega en camino sin cerrar. Pídele el código al cliente y ciérrala para tomar otro pedido." else "You have an open delivery. Ask the customer for the code and close it to take another order."
            "YA_TOMADO" -> if (es) "Otro domiciliario tomó este pedido primero." else "Another courier took this order first."
            "NO_DISPONIBLE" -> if (es) "Este pedido ya no está disponible." else "This order is no longer available."
            "NO_ES_TUYO" -> if (es) "Este pedido ya no está a tu nombre." else "This order is no longer assigned to you."
            "YA_RECOGIDO" -> if (es) "Ya recogiste este pedido; no puedes soltarlo." else "You already picked up this order; you can't release it."
            "TIENDA_SIN_APERTURA" -> if (es) "La tienda aún no ha abierto el día en el sistema. Pídele que haga la apertura y vuelve a ingresar el código." else "The store hasn't opened the day in the system yet. Ask them to open it and enter the code again."
            "SIN_FACTURAR" -> if (es) "La tienda aún no ha cobrado el pedido en el sistema. Pídele que lo entregue desde Pedidos y vuelve a ingresar el código." else "The store hasn't invoiced the order yet. Ask them to hand it over from Orders and enter the code again."
            "CODIGO_INCORRECTO" -> if (es) "El código no coincide. Pídeselo de nuevo a la tienda." else "The code doesn't match. Ask the store again."
            "SIN_RECOGER" -> if (es) "Primero confirma que recogiste el pedido con el código de la tienda." else "First confirm the pickup with the store's code."
            "NO_EN_CAMINO" -> if (es) "Inicia la entrega antes de marcarla como entregada." else "Start the delivery before marking it delivered."
            else -> if (es) "No se pudo completar. Revisa tu conexión e intenta de nuevo." else "Couldn't complete. Check your connection and try again."
        }
    }

    private suspend fun rpc(name: String, args: JsonObject): JsonElement {
        val result = Supabase.rpcRaw(name, args)
        return result.getOrElse { error ->
            val raw = (error as? ApiException)?.message.orEmpty()
            val code = raw.substringBefore(':').ifBlank { "RED" }.let { if (it.startsWith("HTTP") || it == "badResponse" || it == "network") "RED" else it }
            if (code == "SESION_VENCIDA") saveToken(null)
            throw CourierException(code, message(code))
        }
    }

    private suspend fun <T> rpc(serializer: KSerializer<T>, name: String, args: JsonObject): T =
        Supabase.json.decodeFromJsonElement(serializer, rpc(name, args))

    private fun requireToken(): String = token ?: throw CourierException("SESION_VENCIDA", message("SESION_VENCIDA"))

    private fun args(vararg pairs: Pair<String, Any?>) = buildJsonObject {
        pairs.forEach { (key, value) ->
            when (value) {
                null -> put(key, JsonPrimitive(null as String?))
                is String -> put(key, value)
                is Boolean -> put(key, value)
                is Number -> put(key, value)
                else -> put(key, value.toString())
            }
        }
    }

    suspend fun login(identifier: String, password: String): Courier {
        val result = rpc(LoginResult.serializer(), "courier_login", args("p_identifier" to identifier.trim(), "p_password" to password, "p_country_iso" to "CO"))
        saveToken(result.token)
        return result.courier
    }

    suspend fun logout() {
        val current = token ?: return
        saveToken(null)
        runCatching { rpc("courier_logout", args("p_token" to current)) }
    }

    suspend fun me(): Courier = rpc(Courier.serializer(), "courier_me", args("p_token" to requireToken()))

    suspend fun setAvailability(available: Boolean, lat: Double?, lng: Double?): Courier =
        rpc(Courier.serializer(), "courier_set_availability", args("p_token" to requireToken(), "p_available" to available, "p_lat" to lat, "p_lng" to lng))

    suspend fun availableJobs(lat: Double?, lng: Double?): List<CourierJob> =
        rpc(ListSerializer(CourierJob.serializer()), "courier_available_orders", args("p_token" to requireToken(), "p_lat" to lat, "p_lng" to lng))

    suspend fun myJobs(lat: Double?, lng: Double?): List<CourierJob> =
        rpc(ListSerializer(CourierJob.serializer()), "courier_my_orders", args("p_token" to requireToken(), "p_lat" to lat, "p_lng" to lng))

    suspend fun history(): CourierHistory = rpc(CourierHistory.serializer(), "courier_history", args("p_token" to requireToken()))

    suspend fun take(job: CourierJob, lat: Double?, lng: Double?) {
        rpc("courier_take_order", args("p_token" to requireToken(), "p_kind" to job.kind, "p_id" to job.id, "p_lat" to lat, "p_lng" to lng))
    }

    suspend fun release(job: CourierJob) {
        rpc("courier_release_order", args("p_token" to requireToken(), "p_kind" to job.kind, "p_id" to job.id))
    }

    /** Devuelve el id de la entrega: si el pedido no estaba facturado, el servidor lo factura al recogerlo y cambia de id. */
    suspend fun confirmPickup(job: CourierJob, code: String): String {
        val result = rpc("courier_confirm_pickup", args("p_token" to requireToken(), "p_kind" to job.kind, "p_id" to job.id, "p_code" to code))
        return ((result as? JsonObject)?.get("id"))?.jsonPrimitive?.content ?: job.id
    }

    suspend fun startDelivery(job: CourierJob) {
        rpc("courier_start_delivery", args("p_token" to requireToken(), "p_id" to job.id))
    }

    // ---------- Chat de la entrega (función delivery-chat) ----------

    private suspend fun chat(body: JsonObject): ChatResult = Supabase.invoke(ChatResult.serializer(), "delivery-chat", body)

    private fun chatBody(action: String, job: CourierJob, extra: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit = {}) = buildJsonObject {
        put("action", action)
        put("role", "courier")
        put("token", requireToken())
        put("deliveryId", job.id)
        extra()
    }

    /** Cierra la entrega con el código del cliente, quién recibió, una nota y una foto (JPEG en base64). */
    suspend fun complete(job: CourierJob, customerCode: String, receivedBy: String, note: String, jpegBase64: String?) {
        val result = chat(
            chatBody("finish", job) {
                put("customerCode", customerCode)
                put("receivedBy", receivedBy)
                put("note", note)
                jpegBase64?.let { data ->
                    put("image", buildJsonObject { put("data", "data:image/jpeg;base64,$data"); put("contentType", "image/jpeg") })
                }
            },
        )
        if (result.success != true) {
            throw CourierException("ERROR", result.error ?: if (language == AppLanguage.ES) "No se pudo cerrar la entrega." else "Couldn't close the delivery.")
        }
    }

    suspend fun messages(job: CourierJob): List<CourierChatMessage> {
        val result = chat(chatBody("list", job))
        if (result.success != true) throw CourierException("ERROR", result.error ?: message("ERROR"))
        return result.messages.orEmpty()
    }

    suspend fun send(job: CourierJob, text: String): List<CourierChatMessage> {
        val result = chat(chatBody("send", job) { put("body", text) })
        if (result.success != true) throw CourierException("ERROR", result.error ?: message("ERROR"))
        return result.messages.orEmpty()
    }

    /** El cliente no tiene el código de entrega: se le reenvía (el domiciliario no lo ve). */
    suspend fun resendCode(job: CourierJob): String? {
        val result = chat(chatBody("resend_code", job))
        if (result.success != true) throw CourierException("ERROR", result.error ?: message("ERROR"))
        return result.sentTo
    }

    @Serializable
    private data class FilesResult(val photoUrl: String? = null)

    /** Foto del domiciliario (URL firmada, se renueva al entrar). */
    suspend fun myPhotoUrl(): String? = runCatching {
        Supabase.invoke(FilesResult.serializer(), "market-courier-files", buildJsonObject { put("action", "mine"); put("token", requireToken()) }).photoUrl
    }.getOrNull()

    /** Configuración del turno en segundo plano (CourierService: ubicación y avisos). */
    fun shiftConfig(): ShiftConfig? = token?.let {
        ShiftConfig(it, BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_KEY, if (language == AppLanguage.EN) "en" else "es")
    }

    private companion object {
        const val TOKEN_KEY = "courier-token"
    }
}
