package app.ventas365.market

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import app.ventas365.data.ApiException
import app.ventas365.data.Supabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import kotlin.math.max

/** Foto elegida en el teléfono como JPEG reducido (lado mayor ≤ maxSide). */
suspend fun jpegFromUri(context: Context, uri: Uri, maxSide: Int = 1600): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide * 2) sample *= 2
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@runCatching null
        val scale = maxSide.toFloat() / max(bitmap.width, bitmap.height)
        val sized = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true) else bitmap
        ByteArrayOutputStream().also { sized.compress(Bitmap.CompressFormat.JPEG, 82, it) }.toByteArray()
    }.getOrNull()
}

@Serializable
data class SimpleResponse(val success: Boolean? = null, val error: String? = null)

// ---------- Comprobantes de pago ----------

@Serializable
data class ProofStoreRef(val name: String? = null, val logoUrl: String? = null)

@Serializable
data class PaymentProof(
    val id: String,
    val storeId: String,
    val method: String,
    val orderKind: String? = null,
    val orderRef: String? = null,
    val saleId: String? = null,
    val orderNumber: Int? = null,
    val orderTotal: Double? = null,
    val amount: Double? = null,
    val note: String? = null,
    val fileUrl: String = "",
    val status: String = "",
    val rejectionReason: String? = null,
    val customerSeenAt: String? = null,
    val createdAt: String = "",
    val stores: ProofStoreRef? = null,
)

@Serializable
private data class ProofsResponse(val success: Boolean? = null, val proofs: List<PaymentProof>? = null)

// ---------- Reclamos ----------

@Serializable
data class ClaimAttachment(val name: String? = null, val contentType: String? = null, val url: String? = null)

@Serializable
data class ClaimMessage(
    val id: String,
    val author: String,
    val kind: String = "",
    val decision: String? = null,
    val body: String = "",
    val createdAt: String = "",
    val attachments: List<ClaimAttachment> = emptyList(),
)

@Serializable
data class OrderClaim(
    val id: String,
    val storeId: String,
    val storeName: String = "",
    val orderKind: String,
    val orderId: String,
    val orderNumber: Int? = null,
    val status: String,
    val round: Int = 1,
    val updatedAt: String = "",
    val seen: Boolean = true,
    val messages: List<ClaimMessage> = emptyList(),
)

@Serializable
data class ClaimsResponse(val success: Boolean? = null, val error: String? = null, val claims: List<OrderClaim>? = null)

@Serializable
data class ClaimResponse(val success: Boolean? = null, val error: String? = null, val claim: OrderClaim? = null)

// ---------- Chat del pedido ----------

@Serializable
data class ChatMessage(
    val id: String,
    val sender: String,
    val senderName: String? = null,
    val body: String? = null,
    val imageUrl: String? = null,
    val isProof: Boolean? = null,
    val createdAt: String = "",
)

@Serializable
data class ChatResponse(val success: Boolean? = null, val error: String? = null, val status: String? = null, val messages: List<ChatMessage>? = null)

/** Conversación del pedido: la de la entrega o, antes de que la tienda lo cobre, la del pedido. */
sealed interface ChatTarget {
    data class Delivery(val id: String) : ChatTarget
    data class Order(val id: String) : ChatTarget
}

// ---------- Facturación ----------

@Serializable
data class BillingInfo(
    val fullName: String = "",
    val documentType: String = "CC",
    val documentNumber: String = "",
    val dv: String? = null,
    val address: String = "",
    val city: String = "",
    val department: String? = null,
    val email: String = "",
)

@Serializable
private data class BillingResponse(val success: Boolean? = null, val error: String? = null, val field: String? = null, val billing: BillingInfo? = null)

@Serializable
private data class ProfileResponse(val success: Boolean? = null, val error: String? = null, val customer: MarketCustomer? = null)

@Serializable
private data class MediaUpload(val key: String = "", val uploadUrl: String, val publicUrl: String)

@Serializable
private data class MediaUploadResponse(val success: Boolean? = null, val error: String? = null, val uploads: List<MediaUpload>? = null)

/** Comprobantes, reclamos, chat, calificaciones, facturación y perfil (como MarketAPI de iOS). */
object EngagementApi {
    private val jpegType = "image/jpeg".toMediaType()

    private suspend fun <T> multipart(serializer: kotlinx.serialization.KSerializer<T>, function: String, fields: List<Pair<String, String>>, files: List<ByteArray>, fileField: String): T {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM).apply {
            fields.forEach { (name, value) -> addFormDataPart(name, value) }
            files.forEachIndexed { index, bytes -> addFormDataPart(fileField, "foto-${index + 1}.jpg", bytes.toRequestBody(jpegType)) }
        }.build()
        return Supabase.invokeRequest(serializer, function, body)
    }

    // Comprobantes
    suspend fun paymentProofs(token: String): List<PaymentProof> {
        val response = Supabase.invoke<ProofsResponse>("payment-proofs", buildJsonObject { put("action", "mine"); put("token", token) })
        if (response.success != true) throw ApiException("proofs")
        return response.proofs.orEmpty()
    }

    suspend fun markProofsSeen(token: String) {
        runCatching { Supabase.invoke<SimpleResponse>("payment-proofs", buildJsonObject { put("action", "seen"); put("token", token) }) }
    }

    /** Envía el comprobante de un pago (foto) asociado a un pedido o venta. */
    suspend fun submitProof(token: String, storeId: String, method: String, orderKind: String, orderRef: String, amount: Double?, note: String, jpeg: ByteArray): SimpleResponse =
        multipart(
            SimpleResponse.serializer(),
            "payment-proofs",
            buildList {
                add("token" to token)
                add("storeId" to storeId)
                add("method" to method)
                if (orderKind.isNotEmpty() && orderRef.isNotEmpty()) {
                    add("orderKind" to orderKind)
                    add("orderRef" to orderRef)
                }
                amount?.let { add("amount" to Math.round(it).toString()) }
                if (note.isNotBlank()) add("note" to note)
            },
            listOf(jpeg),
            "file",
        )

    // Reclamos
    suspend fun myClaims(token: String): List<OrderClaim> {
        val response = Supabase.invoke<ClaimsResponse>("market-order-claims", buildJsonObject { put("action", "mine"); put("token", token) })
        if (response.success != true) throw ApiException("claims")
        return response.claims.orEmpty()
    }

    suspend fun createClaim(token: String, kind: String, orderId: String, body: String, photos: List<ByteArray>): ClaimResponse = multipart(
        ClaimResponse.serializer(),
        "market-order-claims",
        listOf("action" to "create", "token" to token, "kind" to kind, "id" to orderId, "body" to body),
        photos,
        "files",
    )

    suspend fun replyClaim(token: String, claimId: String, body: String, photos: List<ByteArray>): ClaimResponse = multipart(
        ClaimResponse.serializer(),
        "market-order-claims",
        listOf("action" to "reply", "token" to token, "claimId" to claimId, "body" to body),
        photos,
        "files",
    )

    suspend fun acceptClaim(token: String, claimId: String): ClaimResponse =
        Supabase.invoke("market-order-claims", buildJsonObject { put("action", "accept"); put("token", token); put("claimId", claimId) })

    suspend fun markClaimsSeen(token: String, ids: List<String>) {
        if (ids.isEmpty()) return
        runCatching {
            Supabase.invoke<ClaimsResponse>(
                "market-order-claims",
                buildJsonObject {
                    put("action", "seen")
                    put("token", token)
                    put("ids", buildJsonArray { ids.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } })
                },
            )
        }
    }

    // Chat del pedido (cliente) y calificación de la entrega
    private fun chatBody(action: String, token: String, target: ChatTarget, extra: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit = {}): JsonObject =
        buildJsonObject {
            put("action", action)
            put("role", "customer")
            put("token", token)
            when (target) {
                is ChatTarget.Delivery -> put("deliveryId", target.id)
                is ChatTarget.Order -> put("orderId", target.id)
            }
            extra()
        }

    suspend fun chat(token: String, target: ChatTarget): ChatResponse = Supabase.invoke("delivery-chat", chatBody("list", token, target))

    suspend fun sendChat(token: String, target: ChatTarget, body: String, jpeg: ByteArray?): ChatResponse = Supabase.invoke(
        "delivery-chat",
        chatBody("send", token, target) {
            put("body", body)
            jpeg?.let { bytes -> put("image", buildJsonObject { put("data", Base64.encodeToString(bytes, Base64.NO_WRAP)); put("contentType", "image/jpeg") }) }
        },
    )

    suspend fun rateDelivery(token: String, deliveryId: String, stars: Int, comment: String): ChatResponse = Supabase.invoke(
        "delivery-chat",
        chatBody("rate", token, ChatTarget.Delivery(deliveryId)) {
            put("stars", stars)
            put("comment", comment)
        },
    )

    /** Calificación de la tienda (la tienda la revisa antes de publicarla). */
    suspend fun rateStore(token: String, storeId: String, rating: Int, comment: String): SimpleResponse = Supabase.invoke(
        "submit-store-rating",
        buildJsonObject {
            put("token", token)
            put("storeId", storeId)
            put("rating", rating)
            put("comment", comment)
        },
    )

    // Facturación
    suspend fun billing(token: String): BillingInfo? =
        runCatching { Supabase.invoke<BillingResponse>("market-customer-billing", buildJsonObject { put("action", "get"); put("token", token) }).billing }.getOrNull()

    /** Guarda los datos; devuelve el error, o null si se guardaron. */
    suspend fun saveBilling(token: String, billing: BillingInfo): String? = runCatching {
        val response = Supabase.invoke<BillingResponse>(
            "market-customer-billing",
            buildJsonObject {
                put("action", "save")
                put("token", token)
                put("billing", Supabase.json.encodeToJsonElement(BillingInfo.serializer(), billing))
            },
        )
        if (response.success == true) null else response.error ?: "error"
    }.getOrDefault("network")

    // Foto de perfil: se sube directo a Cloudflare R2 con una URL firmada (media-upload).
    suspend fun uploadAvatar(token: String, jpeg: ByteArray): String {
        val response = Supabase.invoke<MediaUploadResponse>(
            "media-upload",
            buildJsonObject {
                put("action", "sign-upload")
                put("kind", "avatar")
                put("customerToken", token)
                put("files", buildJsonArray { add(buildJsonObject { put("suffix", "avatar.jpg"); put("contentType", "image/jpeg") }) })
            },
        )
        val upload = response.uploads?.firstOrNull()
        if (response.success != true || upload == null) throw ApiException(response.error ?: "upload")
        val request = Request.Builder()
            .url(upload.uploadUrl)
            .header("Cache-Control", "public, max-age=31536000, immutable")
            .put(jpeg.toRequestBody(jpegType))
            .build()
        withContext(Dispatchers.IO) {
            Supabase.http.newCall(request).execute().use { if (!it.isSuccessful) throw ApiException("upload ${it.code}") }
        }
        return upload.publicUrl
    }

    /** Guarda la foto y el celular alternativo (los demás datos los cambia soporte). */
    suspend fun updateProfile(token: String, customer: MarketCustomer, avatarUrl: String?): MarketCustomer? = runCatching {
        Supabase.invoke<ProfileResponse>(
            "market-customer-update-profile",
            buildJsonObject {
                put("token", token)
                put("alternatePhoneCountryIso", customer.alternatePhoneCountryIso)
                put("alternatePhone", customer.alternatePhone)
                put("avatarUrl", avatarUrl)
            },
        ).customer
    }.getOrNull()
}

