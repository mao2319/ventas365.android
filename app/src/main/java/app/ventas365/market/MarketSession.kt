package app.ventas365.market

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.ventas365.data.Supabase
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class MarketCustomer(
    val id: String,
    val fullName: String,
    val documentNumber: String? = null,
    val countryIso: String? = null,
    val phone: String? = null,
    val alternatePhoneCountryIso: String? = null,
    val alternatePhone: String? = null,
    val department: String? = null,
    val city: String? = null,
    val address: String? = null,
    val email: String,
    val avatarUrl: String? = null,
) {
    val phoneLabel: String
        get() {
            if (phone.isNullOrBlank()) return ""
            val dial = DialCountry.all.firstOrNull { it.iso2 == countryIso }?.dialCode
            return listOfNotNull(dial, phone).joinToString(" ")
        }

    val initial: String get() = fullName.trim().take(1).uppercase()
}

data class DialCountry(val iso2: String, val name: String, val dialCode: String) {
    val flag: String get() = flagEmoji(iso2)

    companion object {
        val all = listOf(
            DialCountry("CO", "Colombia", "+57"),
            DialCountry("MX", "México", "+52"),
            DialCountry("PE", "Perú", "+51"),
            DialCountry("EC", "Ecuador", "+593"),
            DialCountry("CL", "Chile", "+56"),
            DialCountry("AR", "Argentina", "+54"),
            DialCountry("VE", "Venezuela", "+58"),
            DialCountry("PA", "Panamá", "+507"),
            DialCountry("CR", "Costa Rica", "+506"),
            DialCountry("GT", "Guatemala", "+502"),
            DialCountry("DO", "República Dominicana", "+1"),
            DialCountry("BO", "Bolivia", "+591"),
            DialCountry("PY", "Paraguay", "+595"),
            DialCountry("UY", "Uruguay", "+598"),
            DialCountry("ES", "España", "+34"),
            DialCountry("US", "Estados Unidos", "+1"),
        )
    }
}

fun flagEmoji(iso: String): String =
    iso.uppercase().take(2).map { Character.toChars(0x1F1E6 + (it - 'A')) }.joinToString("") { String(it) }

/** Registro de cuenta (función `market-customer-register`). */
data class RegisterData(
    var fullName: String = "",
    var documentNumber: String = "",
    var countryIso: String = "CO",
    var phone: String = "",
    var department: String = "",
    var city: String = "",
    var address: String = "",
    var email: String = "",
    var password: String = "",
) {
    fun toJson(): JsonObject = buildJsonObject {
        put("fullName", fullName.trim())
        put("documentNumber", documentNumber.trim())
        put("countryIso", countryIso)
        put("phone", phone.trim())
        put("department", department.trim())
        put("city", city.trim())
        put("address", address.trim())
        put("email", email.trim())
        put("password", password)
    }
}

class LoginException(val reason: String?, val network: Boolean = false) : Exception(reason)
class RegisterException(val field: String?, override val message: String) : Exception(message)

/**
 * Sesión del cliente del Market (como MarketSession de iOS): el token se
 * guarda en el teléfono y se valida con `market-customer-session` al entrar.
 */
class MarketSession(context: Context) {
    private val prefs = context.getSharedPreferences("ventas365_market_session", Context.MODE_PRIVATE)

    var customer by mutableStateOf<MarketCustomer?>(null)
        private set
    var token: String? = prefs.getString(TOKEN_KEY, null)
        private set

    val isSignedIn: Boolean get() = customer != null

    init {
        if (token != null) {
            customer = runCatching { prefs.getString(CUSTOMER_KEY, null)?.let { Supabase.json.decodeFromString(MarketCustomer.serializer(), it) } }.getOrNull()
        }
    }

    @Serializable
    private data class SessionResponse(val valid: Boolean = false, val customer: MarketCustomer? = null)

    @Serializable
    private data class LoginResponse(val success: Boolean? = null, val error: String? = null, val customer: MarketCustomer? = null, val sessionToken: String? = null)

    @Serializable
    private data class BasicResponse(val success: Boolean? = null, val error: String? = null, val field: String? = null)

    @Serializable
    private data class RegisterResponse(
        val success: Boolean? = null,
        val field: String? = null,
        val error: String? = null,
        val customer: MarketCustomer? = null,
        val sessionToken: String? = null,
    )

    @Serializable
    private data class ExistsResponse(val exists: Boolean? = null)

    /** Valida el token guardado y trae los datos al día; si venció, cierra la sesión. */
    suspend fun refresh() {
        val current = token ?: return
        runCatching { Supabase.invoke<SessionResponse>("market-customer-session", buildJsonObject { put("token", current) }) }
            .onSuccess { response ->
                val fresh = response.customer
                if (response.valid && fresh != null) store(current, fresh) else signOut()
            }
        // Sin conexión se conserva la sesión guardada.
    }

    suspend fun signIn(email: String, password: String) = finishLogin(
        buildJsonObject {
            put("identifierType", "email")
            put("email", email.trim())
            put("password", password)
        },
    )

    suspend fun signIn(country: DialCountry, phone: String, password: String) = finishLogin(
        buildJsonObject {
            put("identifierType", "phone")
            put("countryIso", country.iso2)
            put("phone", phone.filter { it.isDigit() })
            put("password", password)
        },
    )

    private suspend fun finishLogin(body: JsonObject) {
        val response = runCatching { Supabase.invoke<LoginResponse>("market-customer-login", body) }.getOrElse {
            throw LoginException(null, network = true)
        }
        val fresh = response.customer
        val newToken = response.sessionToken
        if (response.success != true || fresh == null || newToken == null) throw LoginException(response.error)
        store(newToken, fresh)
    }

    suspend fun requestPasswordReset(email: String, language: String): Boolean = runCatching {
        Supabase.invoke<BasicResponse>(
            "market-customer-request-reset",
            buildJsonObject { put("email", email.trim()); put("language", language) },
        ).success == true
    }.getOrDefault(false)

    suspend fun exists(field: String, value: String, countryIso: String? = null): Boolean = runCatching {
        Supabase.invoke<ExistsResponse>(
            "market-customer-check",
            buildJsonObject {
                put("field", field)
                put("value", value)
                countryIso?.let { put("countryIso", it) }
            },
        ).exists == true
    }.getOrDefault(false)

    /** Envía el código al correo. Devuelve el error, o null si se envió. */
    suspend fun requestRegistrationCode(email: String, language: String): String? = runCatching {
        val response = Supabase.invoke<BasicResponse>(
            "market-request-registration-code",
            buildJsonObject { put("email", email.trim()); put("language", language) },
        )
        if (response.success == true) null else response.error ?: "network"
    }.getOrDefault("network")

    /** Confirma el código. Devuelve el error, o null si es correcto. */
    suspend fun verifyRegistrationCode(email: String, code: String): String? = runCatching {
        val response = Supabase.invoke<BasicResponse>(
            "market-verify-registration-code",
            buildJsonObject { put("email", email.trim()); put("code", code.trim()) },
        )
        if (response.success == true) null else response.error ?: "network"
    }.getOrDefault("network")

    /** Crea la cuenta y deja la sesión iniciada. */
    suspend fun register(data: RegisterData) {
        val response = runCatching { Supabase.invoke<RegisterResponse>("market-customer-register", data.toJson()) }.getOrElse {
            throw RegisterException(null, "network")
        }
        val fresh = response.customer
        val newToken = response.sessionToken
        if (response.success != true || fresh == null || newToken == null) throw RegisterException(response.field, response.error ?: "network")
        store(newToken, fresh)
    }

    /** Elimina la cuenta (pide la contraseña). Devuelve el error, o null si se eliminó. */
    suspend fun deleteAccount(password: String): String? {
        val current = token ?: return "session"
        val response = runCatching {
            Supabase.invoke<BasicResponse>("market-customer-delete", buildJsonObject { put("token", current); put("password", password) })
        }.getOrNull()
        if (response?.success != true) return response?.error ?: "network"
        signOut()
        return null
    }

    /** Guarda los datos nuevos del perfil que devolvió el servidor. */
    fun apply(fresh: MarketCustomer) {
        token?.let { store(it, fresh) }
    }

    fun signOut() {
        token = null
        customer = null
        prefs.edit().clear().apply()
    }

    private fun store(newToken: String, fresh: MarketCustomer) {
        token = newToken
        customer = fresh
        prefs.edit()
            .putString(TOKEN_KEY, newToken)
            .putString(CUSTOMER_KEY, Supabase.json.encodeToString(MarketCustomer.serializer(), fresh))
            .apply()
    }

    private companion object {
        const val TOKEN_KEY = "customer-token"
        const val CUSTOMER_KEY = "market-customer"
    }
}
