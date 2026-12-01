package app.ventas365.data

import app.ventas365.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.serializer
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** La respuesta no llegó o no se pudo leer. */
class ApiException(message: String = "badResponse") : IOException(message)

/**
 * Cliente de Supabase del Market y Domicilios nativos, igual que la app iOS:
 * lectura pública con la clave publicable (las políticas de la base limitan
 * lo que se lee), funciones del servidor y RPC.
 *
 * Las respuestas se leen como en iOS (`convertFromSnakeCase`): las claves
 * `snake_case` pasan a camelCase antes de decodificar, así los mismos modelos
 * sirven para tablas (store_id) y para funciones (storeId).
 */
object Supabase {
    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val key = BuildConfig.SUPABASE_KEY
    private val jsonType = "application/json".toMediaType()

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        isLenient = true
        encodeDefaults = true
    }

    private fun Request.Builder.auth(bearer: String? = null) = apply {
        header("apikey", key)
        header("Authorization", "Bearer ${bearer ?: key}")
    }

    // ---------- Lectura de tablas (PostgREST) ----------

    suspend fun <T> get(serializer: KSerializer<T>, table: String, params: List<Pair<String, String>>): T {
        val url = "$baseUrl/rest/v1/$table".toHttpUrl().newBuilder().apply {
            params.forEach { (name, value) -> addQueryParameter(name, value) }
        }.build()
        val body = execute(Request.Builder().url(url).auth().get().build(), requireOk = true)
        return decode(serializer, body)
    }

    suspend inline fun <reified T> get(table: String, params: List<Pair<String, String>>): T = get(serializer<T>(), table, params)

    /** Escritura en una tabla (favoritos, búsquedas…); devuelve el cuerpo. */
    suspend fun rest(
        method: String,
        table: String,
        params: List<Pair<String, String>> = emptyList(),
        body: String? = null,
        prefer: String? = null,
    ): String {
        val url = "$baseUrl/rest/v1/$table".toHttpUrl().newBuilder().apply {
            params.forEach { (name, value) -> addQueryParameter(name, value) }
        }.build()
        val request = Request.Builder().url(url).auth().apply {
            prefer?.let { header("Prefer", it) }
            method(method, body?.toRequestBody(jsonType))
        }.build()
        return execute(request, requireOk = true)
    }

    // ---------- RPC ----------

    suspend fun <T> rpc(serializer: KSerializer<T>, name: String, body: JsonObject = JsonObject(emptyMap()), bearer: String? = null): T {
        val request = Request.Builder()
            .url("$baseUrl/rest/v1/rpc/$name")
            .auth(bearer)
            .post(body.toString().toRequestBody(jsonType))
            .build()
        return decode(serializer, execute(request, requireOk = true))
    }

    suspend inline fun <reified T> rpc(name: String, body: JsonObject = JsonObject(emptyMap())): T = rpc(serializer<T>(), name, body)

    /**
     * RPC que puede fallar con un mensaje de la base (RAISE EXCEPTION): el
     * mensaje se entrega tal cual para traducirlo (NO_ES_TUYO, CODIGO_INCORRECTO…).
     */
    suspend fun rpcRaw(name: String, body: JsonObject): Result<JsonElement> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/$name")
                .auth()
                .post(body.toString().toRequestBody(jsonType))
                .build()
            http.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { (json.parseToJsonElement(text) as JsonObject)["message"] }
                        .getOrNull()
                        ?.let { (it as? JsonPrimitive)?.content }
                    throw ApiException(message ?: "badResponse")
                }
                camelize(if (text.isBlank()) JsonPrimitive(null as String?) else json.parseToJsonElement(text))
            }
        }
    }

    // ---------- Funciones del servidor ----------

    /**
     * Llama a `/functions/v1/<nombre>` con cuerpo JSON. Las funciones del
     * Market responden 200 con `success: false` en los errores esperados; un
     * 4xx/5xx con cuerpo legible también se decodifica.
     */
    suspend fun <T> invoke(serializer: KSerializer<T>, function: String, body: JsonElement): T {
        val request = Request.Builder()
            .url("$baseUrl/functions/v1/$function")
            .auth()
            .post(body.toString().toRequestBody(jsonType))
            .build()
        return decode(serializer, execute(request, requireOk = false))
    }

    suspend inline fun <reified T> invoke(function: String, body: JsonElement): T = invoke(serializer<T>(), function, body)

    /** Igual que [invoke] pero con un cuerpo armado por quien llama (multipart). */
    suspend fun <T> invokeRequest(serializer: KSerializer<T>, function: String, requestBody: okhttp3.RequestBody): T {
        val request = Request.Builder().url("$baseUrl/functions/v1/$function").auth().post(requestBody).build()
        return decode(serializer, execute(request, requireOk = false))
    }

    // ---------- Internos ----------

    suspend fun execute(request: Request, requireOk: Boolean): String = withContext(Dispatchers.IO) {
        try {
            http.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (requireOk && !response.isSuccessful) throw ApiException("HTTP ${response.code}")
                text
            }
        } catch (error: IOException) {
            throw if (error is ApiException) error else ApiException(error.message ?: "network")
        }
    }

    fun <T> decode(serializer: KSerializer<T>, text: String): T = try {
        json.decodeFromJsonElement(serializer, camelize(json.parseToJsonElement(text)))
    } catch (error: Exception) {
        throw ApiException("decode: ${error.message}")
    }

    /** `store_id` → `storeId`, recursivo (como `convertFromSnakeCase` de iOS). */
    fun camelize(element: JsonElement): JsonElement = when (element) {
        is JsonObject -> JsonObject(element.entries.associate { (name, value) -> toCamel(name) to camelize(value) })
        is JsonArray -> JsonArray(element.map(::camelize))
        else -> element
    }

    private fun toCamel(name: String): String {
        if (!name.contains('_')) return name
        val leading = name.takeWhile { it == '_' }
        val parts = name.trimStart('_').split('_').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return name
        return leading + parts.first() + parts.drop(1).joinToString("") { part -> part.replaceFirstChar { it.uppercase() } }
    }

    /** Lista para filtros `in.(a,b,c)`. */
    fun inList(ids: Collection<String>) = "in.(${ids.joinToString(",")})"
}
