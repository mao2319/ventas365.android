package app.ventas365

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Turno del domiciliario (módulo Domicilios). Mientras está conectado:
 *  - toma la ubicación del GPS y la envía a Supabase (courier_ping_location),
 *    así la tienda y quien espera el pedido lo ven moverse en el mapa;
 *  - cada 30 s revisa los domicilios disponibles y sus pedidos en curso, y
 *    avisa con una notificación (y vibración) cuando hay uno nuevo o un
 *    mensaje nuevo del cliente, aunque la app esté cerrada o el celular
 *    bloqueado.
 * Es un servicio en primer plano (Android lo exige para usar la ubicación
 * con la app en segundo plano) y deja una notificación fija "Estás conectado".
 * Los datos del turno se guardan para retomarlo si Android reinicia el
 * servicio.
 */
class CourierService : Service(), LocationListener {
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private var config: ShiftConfig? = null
    private var lastLocation: Location? = null
    private var lastPingAt = 0L
    private var knownJobs: Set<String>? = null
    private var knownMessages: Map<String, Int>? = null

    private val poll = object : Runnable {
        override fun run() {
            checkJobs()
            main.postDelayed(this, POLL_MILLIS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopShift()
            return START_NOT_STICKY
        }
        val shift = ShiftConfig.fromIntent(intent) ?: ShiftConfig.load(this)
        if (shift == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        shift.save(this)
        val restarted = config != null
        config = shift
        createChannels(this)
        try {
            val notification = ongoingNotification(shift.language)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(ONGOING_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(ONGOING_ID, notification)
            }
        } catch (_: Exception) {
            // Sin permiso de ubicación (o Android no deja iniciarlo ahora):
            // la página sigue mandando la ubicación mientras esté abierta.
            stopSelf()
            return START_NOT_STICKY
        }
        if (!restarted) {
            startLocation()
            main.removeCallbacks(poll)
            main.postDelayed(poll, 2_000)
        }
        return START_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun startLocation() {
        if (!hasLocationPermission(this)) return
        val manager = getSystemService(LOCATION_SERVICE) as LocationManager
        for (provider in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            if (runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)) {
                runCatching { manager.requestLocationUpdates(provider, LOCATION_MILLIS, LOCATION_METERS, this, Looper.getMainLooper()) }
                runCatching { manager.getLastKnownLocation(provider) }.getOrNull()?.let { if (lastLocation == null) lastLocation = it }
            }
        }
    }

    override fun onLocationChanged(location: Location) {
        val previous = lastLocation
        // GPS primero: la de red solo si no hay una mejor reciente.
        if (previous != null && location.provider == LocationManager.NETWORK_PROVIDER &&
            previous.provider == LocationManager.GPS_PROVIDER && location.time - previous.time < 60_000
        ) {
            return
        }
        lastLocation = location
        val now = System.currentTimeMillis()
        if (now - lastPingAt < PING_MILLIS) return
        lastPingAt = now
        val shift = config ?: return
        io.execute {
            val result = rpc(
                shift,
                "courier_ping_location",
                JSONObject().put("p_token", shift.token).put("p_lat", location.latitude).put("p_lng", location.longitude),
            )
            if (result.sessionExpired) main.post { stopShift() }
        }
    }

    @Deprecated("Requerido en API < 29")
    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit

    override fun onProviderEnabled(provider: String) = Unit

    override fun onProviderDisabled(provider: String) = Unit

    private fun checkJobs() {
        val shift = config ?: return
        val location = lastLocation
        io.execute {
            val position = JSONObject().put("p_token", shift.token)
                .put("p_lat", location?.latitude ?: JSONObject.NULL)
                .put("p_lng", location?.longitude ?: JSONObject.NULL)
            val available = rpc(shift, "courier_available_orders", position)
            if (available.sessionExpired) {
                main.post { stopShift() }
                return@execute
            }
            (available.body as? JSONArray)?.let { jobs ->
                val ids = (0 until jobs.length()).mapNotNull { jobs.optJSONObject(it)?.optString("id") }.toSet()
                val previous = knownJobs
                knownJobs = ids
                val fresh = if (previous == null) emptyList() else (0 until jobs.length()).mapNotNull { jobs.optJSONObject(it) }.filter { it.optString("id") !in previous }
                if (fresh.isNotEmpty() && !MainActivity.inForeground) {
                    val first = fresh.first()
                    val store = first.optJSONObject("store")?.optString("name").orEmpty()
                    val strings = CourierStrings.of(shift.language)
                    val body = if (fresh.size == 1) strings.newJobBody(store, first.optDouble("distanceKm", Double.NaN)) else strings.newJobsBody(fresh.size)
                    notify(this, strings.newJobTitle, body, JOBS_ID)
                }
            }
            val mine = rpc(shift, "courier_my_orders", position)
            (mine.body as? JSONArray)?.let { jobs ->
                val counts = (0 until jobs.length()).mapNotNull { jobs.optJSONObject(it) }.associate { it.optString("id") to it.optInt("customerMessages", 0) }
                val previous = knownMessages
                knownMessages = counts
                if (previous != null && !MainActivity.inForeground) {
                    val grew = counts.filter { (id, count) -> count > (previous[id] ?: 0) }
                    if (grew.isNotEmpty()) {
                        val strings = CourierStrings.of(shift.language)
                        notify(this, strings.messageTitle, strings.messageBody, MESSAGES_ID)
                    }
                }
            }
        }
    }

    private fun stopShift() {
        ShiftConfig.clear(this)
        config = null
        main.removeCallbacks(poll)
        runCatching { (getSystemService(LOCATION_SERVICE) as LocationManager).removeUpdates(this) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        main.removeCallbacks(poll)
        runCatching { (getSystemService(LOCATION_SERVICE) as LocationManager).removeUpdates(this) }
        io.shutdown()
        super.onDestroy()
    }

    private fun ongoingNotification(language: String): Notification {
        val strings = CourierStrings.of(language)
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, CourierService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_SHIFT)
            .setSmallIcon(R.drawable.ic_domicilios)
            .setContentTitle(strings.onlineTitle)
            .setContentText(strings.onlineBody)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openApp(this))
            .addAction(0, strings.disconnect, stop)
            .build()
    }

    /** Respuesta de un RPC de Supabase. */
    private class RpcResult(val body: Any?, val sessionExpired: Boolean)

    private fun rpc(shift: ShiftConfig, function: String, args: JSONObject): RpcResult {
        return try {
            val connection = (URL("${shift.supabaseUrl}/rest/v1/rpc/$function").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("apikey", shift.anonKey)
                setRequestProperty("Authorization", "Bearer ${shift.anonKey}")
                setRequestProperty("Content-Type", "application/json")
            }
            connection.outputStream.use { it.write(args.toString().toByteArray()) }
            val code = connection.responseCode
            val text = (if (code in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            connection.disconnect()
            if (code !in 200..299) {
                // La sesión del domiciliario venció o se cerró en otro lado.
                return RpcResult(null, text.contains("SESION", ignoreCase = true))
            }
            val trimmed = text.trim()
            RpcResult(
                when {
                    trimmed.startsWith("[") -> JSONArray(trimmed)
                    trimmed.startsWith("{") -> JSONObject(trimmed)
                    else -> null
                },
                false,
            )
        } catch (_: Exception) {
            RpcResult(null, false)
        }
    }

    companion object {
        private const val ACTION_STOP = "app.ventas365.courier.STOP"
        const val EXTRA_SECTION = "app.ventas365.section"
        private const val CHANNEL_SHIFT = "courier_shift"
        private const val CHANNEL_ALERTS = "courier_alerts"
        private const val ONGOING_ID = 3650
        private const val JOBS_ID = 3651
        private const val MESSAGES_ID = 3652
        private const val GENERIC_ID = 3653
        private const val POLL_MILLIS = 30_000L
        private const val PING_MILLIS = 20_000L
        private const val LOCATION_MILLIS = 10_000L
        private const val LOCATION_METERS = 15f

        fun start(context: Context, shift: ShiftConfig) {
            val intent = shift.toIntent(Intent(context, CourierService::class.java))
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // Android no deja iniciar el servicio ahora: queda la página.
            }
        }

        fun stop(context: Context) {
            ShiftConfig.clear(context)
            context.stopService(Intent(context, CourierService::class.java))
        }

        fun hasLocationPermission(context: Context) =
            listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }

        fun createChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val language = ShiftConfig.load(context)?.language ?: "es"
            val strings = CourierStrings.of(language)
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_SHIFT, strings.shiftChannel, NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) },
            )
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ALERTS, strings.alertsChannel, NotificationManager.IMPORTANCE_HIGH).apply {
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 250, 120, 250)
                },
            )
        }

        private fun openApp(context: Context): PendingIntent =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java)
                    .putExtra(EXTRA_SECTION, Section.DOMICILIOS.name)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        /** Aviso con sonido y vibración que abre Domicilios al tocarlo. */
        @SuppressLint("MissingPermission")
        fun notify(context: Context, title: String, body: String, id: Int = GENERIC_ID) {
            createChannels(context)
            val manager = NotificationManagerCompat.from(context)
            if (!manager.areNotificationsEnabled()) return
            val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
                .setSmallIcon(R.drawable.ic_domicilios)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setAutoCancel(true)
                .setContentIntent(openApp(context))
                .build()
            runCatching { manager.notify(id, notification) }
        }

        /** Patrón "0,250,120,250" (ms: espera, vibra, espera, vibra…). */
        fun vibrate(context: Context, pattern: String) {
            val timings = pattern.split(',').mapNotNull { it.trim().toLongOrNull()?.coerceIn(0, 2_000) }.take(10)
            if (timings.isEmpty()) return
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings.toLongArray(), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings.toLongArray(), -1)
            }
        }
    }
}

/** Lo que el turno necesita para hablar con Supabase como el domiciliario. */
data class ShiftConfig(val token: String, val supabaseUrl: String, val anonKey: String, val language: String) {
    fun toIntent(intent: Intent): Intent =
        intent.putExtra(KEY_TOKEN, token).putExtra(KEY_URL, supabaseUrl).putExtra(KEY_KEY, anonKey).putExtra(KEY_LANGUAGE, language)

    fun save(context: Context) {
        prefs(context).edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_URL, supabaseUrl)
            .putString(KEY_KEY, anonKey)
            .putString(KEY_LANGUAGE, language)
            .apply()
    }

    companion object {
        private const val KEY_TOKEN = "courier_token"
        private const val KEY_URL = "courier_supabase_url"
        private const val KEY_KEY = "courier_anon_key"
        private const val KEY_LANGUAGE = "courier_language"

        private fun prefs(context: Context) = context.getSharedPreferences("ventas365_courier", Context.MODE_PRIVATE)

        /** Solo acepta un proyecto de Supabase por https. */
        fun of(token: String?, supabaseUrl: String?, anonKey: String?, language: String?): ShiftConfig? {
            val url = supabaseUrl?.trimEnd('/') ?: return null
            if (token.isNullOrBlank() || anonKey.isNullOrBlank() || token.length > 128) return null
            val host = runCatching { URL(url) }.getOrNull()?.takeIf { it.protocol == "https" }?.host ?: return null
            if (!host.endsWith(".supabase.co")) return null
            return ShiftConfig(token, url, anonKey, if (language == "en") "en" else "es")
        }

        fun fromIntent(intent: Intent?): ShiftConfig? =
            intent?.let { of(it.getStringExtra(KEY_TOKEN), it.getStringExtra(KEY_URL), it.getStringExtra(KEY_KEY), it.getStringExtra(KEY_LANGUAGE)) }

        fun load(context: Context): ShiftConfig? = prefs(context).let {
            of(it.getString(KEY_TOKEN, null), it.getString(KEY_URL, null), it.getString(KEY_KEY, null), it.getString(KEY_LANGUAGE, null))
        }

        fun clear(context: Context) = prefs(context).edit().clear().apply()
    }
}

/** Textos de las notificaciones del turno. */
data class CourierStrings(
    val shiftChannel: String,
    val alertsChannel: String,
    val onlineTitle: String,
    val onlineBody: String,
    val disconnect: String,
    val newJobTitle: String,
    val messageTitle: String,
    val messageBody: String,
    private val oneJob: String,
    private val oneJobNear: String,
    private val manyJobs: String,
) {
    fun newJobBody(store: String, km: Double): String =
        if (km.isNaN()) oneJob.format(store) else oneJobNear.format(store, if (km < 1) "${(km * 1000).toInt()} m" else "%.1f km".format(km))

    fun newJobsBody(count: Int): String = manyJobs.format(count)

    companion object {
        fun of(language: String) = if (language == "en") EN else ES

        private val ES = CourierStrings(
            shiftChannel = "Turno de domicilios",
            alertsChannel = "Domicilios nuevos y mensajes",
            onlineTitle = "Estás conectado",
            onlineBody = "Recibes domicilios nuevos y tu ubicación se comparte con tus pedidos en curso.",
            disconnect = "Desconectarme",
            newJobTitle = "🛵 Nuevo domicilio disponible",
            messageTitle = "💬 Nuevo mensaje del cliente",
            messageBody = "Toca para ver el mensaje de tu pedido en curso.",
            oneJob = "%s tiene un pedido para llevar. Tómalo antes que otro.",
            oneJobNear = "%s · a %s. Tómalo antes que otro.",
            manyJobs = "Hay %d domicilios nuevos disponibles.",
        )
        private val EN = CourierStrings(
            shiftChannel = "Delivery shift",
            alertsChannel = "New deliveries and messages",
            onlineTitle = "You're online",
            onlineBody = "You'll get new deliveries and your location is shared with your active orders.",
            disconnect = "Go offline",
            newJobTitle = "🛵 New delivery available",
            messageTitle = "💬 New message from the customer",
            messageBody = "Tap to see the message about your active order.",
            oneJob = "%s has an order to deliver. Take it before someone else does.",
            oneJobNear = "%s · %s away. Take it before someone else does.",
            manyJobs = "There are %d new deliveries available.",
        )
    }
}
