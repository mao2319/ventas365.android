package app.ventas365.courier

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.LocationManager
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.ventas365.AppLanguage
import app.ventas365.ShiftConfig
import app.ventas365.market.Card
import app.ventas365.market.CenteredMessage
import app.ventas365.market.Field
import app.ventas365.market.Money
import app.ventas365.market.OrderDate
import app.ventas365.market.RemoteImage
import app.ventas365.market.SaleRed
import app.ventas365.market.titleCase
import app.ventas365.ui.theme.BrandGreen
import app.ventas365.ui.theme.BrandGreenTint
import app.ventas365.ui.theme.BrandOrange
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import app.ventas365.ui.theme.Paper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

class CourierText(val language: AppLanguage) {
    private fun pick(es: String, en: String) = if (language == AppLanguage.ES) es else en
    val title get() = pick("Domicilios", "Deliveries")
    val signInTitle get() = pick("Entra como domiciliario", "Sign in as a courier")
    val signInBody get() = pick("Toma pedidos de las tiendas del Market cerca de ti y gana por cada entrega.", "Take orders from Market stores near you and earn on every delivery.")
    val identifier get() = pick("Correo o celular", "Email or phone")
    val password get() = pick("Contraseña", "Password")
    val signIn get() = pick("Entrar", "Sign in")
    val noAccount get() = pick("¿Aún no eres domiciliario? Regístrate", "Not a courier yet? Sign up")
    val tabAvailable get() = pick("Disponibles", "Available")
    val tabMine get() = pick("Mis pedidos", "My orders")
    val history get() = pick("Historial", "History")
    val profile get() = pick("Perfil", "Profile")
    val online get() = pick("Conectado", "Online")
    val offline get() = pick("Desconectado", "Offline")
    val offlineTitle get() = pick("Estás desconectado", "You're offline")
    val offlineBody get() = pick("Conéctate para ver los domicilios disponibles cerca de ti y recibir avisos de los nuevos.", "Go online to see deliveries near you and get alerts for new ones.")
    val goOnline get() = pick("Conectarme", "Go online")
    val waitingTitle get() = pick("Esperando domicilios", "Waiting for deliveries")
    val waitingBody get() = pick("Apenas una tienda acepte un pedido a domicilio te aparece aquí y te avisamos.", "As soon as a store accepts a delivery order it shows up here and we let you know.")
    val noMineTitle get() = pick("No tienes pedidos en curso", "No orders in progress")
    val noMineBody get() = pick("Toma un domicilio en Disponibles y aquí te guiamos paso a paso.", "Take a delivery in Available and we'll guide you step by step here.")
    val take get() = pick("Tomar pedido", "Take order")
    val taken get() = pick("¡Pedido tomado! Ve a la tienda a recogerlo.", "Order taken! Head to the store to pick it up.")
    val items get() = pick("productos", "items")
    val fee get() = pick("Domicilio", "Delivery fee")
    val feeByCustomer get() = pick("Lo paga el cliente al recibir", "Paid by the customer on delivery")
    val feeByStore get() = pick("Lo paga la tienda al recoger", "Paid by the store at pickup")
    val cash get() = pick("Cobra al entregar", "Collect on delivery")
    val away get() = pick("de distancia", "away")
    val suspended get() = pick("Tu cuenta está suspendida. Escríbenos para revisarla.", "Your account is suspended. Contact us to review it.")
    val stepPickup get() = pick("1. Recoger en la tienda", "1. Pick up at the store")
    val stepLeave get() = pick("2. Salir hacia el cliente", "2. Head to the customer")
    val stepDeliver get() = pick("3. Entregar al cliente", "3. Deliver to the customer")
    val pickupHint get() = pick("Dile a la tienda el número del pedido. Al entregártelo te dan un código: escríbelo aquí.", "Tell the store the order number. When they hand it over they give you a code: enter it here.")
    val storeCode get() = pick("Código de la tienda", "Store code")
    val confirmPickup get() = pick("Confirmar recogida", "Confirm pickup")
    val pickedUp get() = pick("¡Pedido recogido! Ya puedes salir hacia el cliente.", "Order picked up! You can head to the customer.")
    val startDelivery get() = pick("Iniciar entrega", "Start delivery")
    val started get() = pick("¡En camino! El cliente ya ve que vas hacia su dirección.", "On the way! The customer can see you're heading over.")
    val customerCode get() = pick("Código de entrega del cliente", "Customer delivery code")
    val customerCodeHint get() = pick("El cliente lo ve en su pedido del Market. Sin este código no puedes cerrar la entrega.", "The customer sees it in their Market order. Without it you can't close the delivery.")
    val receivedBy get() = pick("¿Quién recibió? (opcional)", "Who received it? (optional)")
    val note get() = pick("Nota de entrega (obligatoria)", "Delivery note (required)")
    val addPhoto get() = pick("Foto de soporte (obligatoria)", "Proof photo (required)")
    val changePhoto get() = pick("Cambiar foto de soporte", "Change proof photo")
    val missing get() = pick("Para marcar entregado: código del cliente, nota y foto.", "To mark delivered: customer code, note and photo.")
    val finish get() = pick("Marcar entregado", "Mark delivered")
    val finished get() = pick("¡Entrega cerrada! Buen trabajo.", "Delivery closed! Good job.")
    val resendCode get() = pick("Reenviar el código al cliente", "Resend the code to the customer")
    fun codeSent(to: String?) = pick("Código enviado a ${to ?: "su correo"}.", "Code sent to ${to ?: "their email"}.")
    val release get() = pick("No puedo llevarlo: soltar pedido", "I can't take it: release order")
    val directions get() = pick("Cómo llegar", "Directions")
    val callStore get() = pick("Llamar a la tienda", "Call the store")
    val callCustomer get() = pick("Llamar al cliente", "Call the customer")
    val chat get() = pick("Chat con el cliente", "Chat with the customer")
    val write get() = pick("Escribe un mensaje", "Write a message")
    val send get() = pick("Enviar", "Send")
    val close get() = pick("Cerrar", "Close")
    val deliveries get() = pick("Entregas", "Deliveries")
    val today get() = pick("Hoy", "Today")
    val earnings get() = pick("Domicilios", "Fees")
    val tips get() = pick("Propinas", "Tips")
    val noHistory get() = pick("Aún no tienes entregas.", "You have no deliveries yet.")
    val signOut get() = pick("Cerrar sesión", "Sign out")
    val vehicle get() = pick("Vehículo", "Vehicle")
    val retry get() = pick("Reintentar", "Try again")
    val appHome get() = pick("Inicio de Ventas365", "Ventas365 home")
    val forgot get() = pick("Olvidé mi contraseña", "Forgot my password")
    val activity get() = pick("Actividad", "Activity")
    val noActivityTitle get() = pick("Sin actividad todavía", "No activity yet")
    val noActivityBody get() = pick("Aquí verás los domicilios nuevos, los que toman otros y cada cambio de tus pedidos.", "Here you'll see new deliveries, the ones others take and every change to your orders.")
    val earnedToday get() = pick("Ganado hoy", "Earned today")
    val earnedWeek get() = pick("Últimos 7 días", "Last 7 days")
    fun deliveriesCount(count: Int) = if (count == 1) pick("1 entrega", "1 delivery") else pick("$count entregas", "$count deliveries")
    val availableNear get() = pick("Disponibles cerca de ti", "Available near you")
    fun availableCount(count: Int) = if (count == 1) pick("1 disponible", "1 available") else pick("$count disponibles", "$count available")
    val noAvailable get() = pick("No hay pedidos disponibles ahora. Te avisamos cuando llegue uno.", "No orders available right now. We'll let you know when one arrives.")
    val onlineHint get() = pick("Recibes avisos de pedidos disponibles y la tienda y el cliente ven tu ubicación mientras llevas un pedido.", "You get alerts for available orders, and the store and customer see your location while you carry an order.")
    val offlineHint get() = pick("Conéctate para ver y tomar pedidos disponibles.", "Go online to see and take available orders.")
    val seeAvailable get() = pick("Ver domicilios disponibles", "See available deliveries")
    val instructions get() = pick("Indicaciones", "Notes")
}

@SuppressLint("MissingPermission")
private fun lastLocation(context: Context): Pair<Double, Double>? {
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!granted) return null
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val location = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
        .maxByOrNull { it.time } ?: return null
    return location.latitude to location.longitude
}

private enum class CourierTab { AVAILABLE, MINE, ACTIVITY, HISTORY, PROFILE }

/**
 * Domicilios nativo (como CourierHub de iOS). `onStartShift` / `onStopShift`
 * encienden el turno en segundo plano (ubicación y avisos de pedidos nuevos).
 */
@Composable
fun CourierHub(
    language: AppLanguage,
    onStartShift: (ShiftConfig) -> Unit,
    onStopShift: () -> Unit,
    onOpenWeb: (String) -> Unit,
    onNavigate: (app.ventas365.Section?) -> Unit,
) {
    val context = LocalContext.current
    val api = remember(language) { CourierApi(context, language) }
    val text = remember(language) { CourierText(language) }
    var courier by remember { mutableStateOf<Courier?>(null) }
    var checking by remember { mutableStateOf(api.token != null) }

    LaunchedEffect(Unit) {
        if (api.token != null) {
            courier = runCatching { api.me() }.getOrNull()
            checking = false
        }
    }

    val current = courier
    Box(Modifier.fillMaxSize().background(Paper)) {
        when {
            checking -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BrandGreen) }
            current == null -> {
                BackHandler { onNavigate(null) }
                CourierLogin(api, text, onOpenWeb, onNavigate) { courier = it }
            }
            else -> CourierDashboard(current, api, text, onStartShift, onStopShift, onNavigate, onCourierChange = { courier = it })
        }
    }
}

/** Barra de Domicilios: ☰ y el título (como la de iOS). */
@Composable
private fun CourierTopBar(title: String, language: AppLanguage, onNavigate: (app.ventas365.Section?) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Paper).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        app.ventas365.AppMenuButton(language, app.ventas365.Section.DOMICILIOS, BrandGreen, onNavigate)
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1)
    }
}

@Composable
private fun CourierLogin(api: CourierApi, text: CourierText, onOpenWeb: (String) -> Unit, onNavigate: (app.ventas365.Section?) -> Unit, onSignedIn: (Courier) -> Unit) {
    val scope = rememberCoroutineScope()
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        CourierTopBar(text.title, text.language, onNavigate)
        Box(Modifier.weight(1f)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(Modifier.padding(top = 24.dp).size(96.dp).clip(CircleShape).background(BrandGreenTint), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.DirectionsBike, null, tint = BrandGreen, modifier = Modifier.size(44.dp))
                }
                Text(text.signInTitle, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center)
                Text(text.signInBody, fontSize = 15.sp, color = InkMuted, textAlign = TextAlign.Center)
                Field(identifier, text.identifier, KeyboardType.Email) { identifier = it }
                Field(password, text.password, KeyboardType.Password, password = true) { password = it }
                error?.let { Text(it, color = SaleRed, fontSize = 14.sp, modifier = Modifier.fillMaxWidth()) }
                Button(
                    enabled = !working && identifier.isNotBlank() && password.isNotBlank(),
                    onClick = {
                        working = true
                        error = null
                        scope.launch {
                            runCatching { api.login(identifier, password) }
                                .onSuccess(onSignedIn)
                                .onFailure { error = it.message }
                            working = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    if (working) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp)) else Text(text.signIn, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
                // El registro (datos, foto y documento) y la contraseña olvidada están en el sitio.
                TextButton(onClick = { onOpenWeb("/domicilios?registro=1") }) { Text(text.noAccount, color = BrandGreen, fontWeight = FontWeight.SemiBold) }
                TextButton(onClick = { onOpenWeb("/domicilios") }) { Text(text.forgot, color = InkMuted) }
            }
            app.ventas365.SupportFloatingButton(text.language, BrandGreen, Modifier.align(Alignment.BottomEnd).padding(16.dp))
        }
    }
}

/** Un evento de Actividad (domicilio nuevo, otro lo tomó, cambio en tus pedidos). */
private data class ActivityItem(val tone: Color, val text: String, val at: Long = System.currentTimeMillis())

@Composable
private fun CourierDashboard(
    courier: Courier,
    api: CourierApi,
    text: CourierText,
    onStartShift: (ShiftConfig) -> Unit,
    onStopShift: () -> Unit,
    onNavigate: (app.ventas365.Section?) -> Unit,
    onCourierChange: (Courier?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val es = text.language == AppLanguage.ES
    val place = remember { app.ventas365.market.UserPlace.get(context) }
    var tab by rememberSaveable { mutableStateOf(CourierTab.AVAILABLE) }
    var available by remember { mutableStateOf<List<CourierJob>>(emptyList()) }
    var mine by remember { mutableStateOf<List<CourierJob>>(emptyList()) }
    var openJobId by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var photoUrl by remember { mutableStateOf<String?>(null) }
    var earnings by remember { mutableStateOf<Triple<Int, Double, Double>?>(null) }
    var activity by remember { mutableStateOf<List<ActivityItem>>(emptyList()) }
    var unseen by remember { mutableStateOf(0) }
    var lastAvailable by remember { mutableStateOf<Map<String, CourierJob>?>(null) }
    var lastMine by remember { mutableStateOf<Map<String, CourierJob>?>(null) }

    fun notice(message: String) = scope.launch { snackbar.showSnackbar(message) }

    // Qué cambió desde la última consulta (como la web y iOS).
    fun diff(fresh: List<CourierJob>, newMine: List<CourierJob>) {
        val events = mutableListOf<ActivityItem>()
        val previousAvailable = lastAvailable
        if (previousAvailable != null) {
            val freshIds = fresh.map { it.id }.toSet()
            val mineIds = newMine.map { it.id }.toSet()
            fresh.filter { it.id !in previousAvailable }.forEach { job ->
                val fee = job.deliveryFee?.let { " · " + (if (es) "Ganas " else "Earn ") + Money.format(it) } ?: ""
                events += ActivityItem(BrandGreen, (if (es) "Nuevo domicilio en " else "New delivery at ") + job.store.name.titleCase() + fee)
            }
            previousAvailable.values.filter { it.id !in freshIds && it.id !in mineIds }.forEach { job ->
                events += ActivityItem(
                    InkMuted,
                    if (es) "${job.numberLabel} de ${job.store.name.titleCase()} ya no está disponible" else "${job.numberLabel} from ${job.store.name.titleCase()} is no longer available",
                )
            }
        }
        val previousMine = lastMine
        if (previousMine != null) {
            newMine.forEach { job ->
                val before = previousMine[job.id] ?: return@forEach
                if (before.status != job.status || before.stage != job.stage || before.pickedUpAt != job.pickedUpAt) {
                    events += ActivityItem(app.ventas365.ui.theme.BrandViolet, (if (es) "Tu pedido " else "Your order ") + "${job.numberLabel}: " + phaseLabel(job, text))
                }
                if ((job.customerMessages ?: 0) > (before.customerMessages ?: 0)) {
                    events += ActivityItem(app.ventas365.ui.theme.BrandViolet, if (es) "Nuevo mensaje del cliente en ${job.numberLabel}" else "New customer message on ${job.numberLabel}")
                }
            }
            val newIds = newMine.map { it.id }.toSet()
            previousMine.values.filter { it.id !in newIds }.forEach { job ->
                events += ActivityItem(BrandOrange, if (es) "${job.numberLabel} de ${job.store.name.titleCase()} salió de tus pedidos" else "${job.numberLabel} from ${job.store.name.titleCase()} left your orders")
            }
        }
        if (events.isNotEmpty()) {
            activity = (events.reversed() + activity).take(60)
            if (tab != CourierTab.ACTIVITY) unseen += events.size
        }
        lastAvailable = fresh.associateBy { it.id }
        lastMine = newMine.associateBy { it.id }
    }

    suspend fun loadEarnings() {
        val history = runCatching { api.history() }.getOrNull() ?: return
        val now = java.time.OffsetDateTime.now()
        var todayCount = 0
        var todayTotal = 0.0
        var weekTotal = 0.0
        history.rows.forEach { row ->
            val date = app.ventas365.market.OrderDate.parse(row.deliveredAt) ?: return@forEach
            val amount = (row.deliveryFee ?: 0.0) + (row.tip ?: 0.0)
            if (date.isAfter(now.minusDays(7))) weekTotal += amount
            if (date.atZoneSameInstant(java.time.ZoneId.systemDefault()).toLocalDate() == java.time.LocalDate.now()) {
                todayCount += 1
                todayTotal += amount
            }
        }
        earnings = Triple(todayCount, todayTotal, weekTotal)
    }

    suspend fun refresh() {
        val location = lastLocation(context)
        val newMine = runCatching { api.myJobs(location?.first, location?.second) }
            .onFailure { if ((it as? CourierException)?.code == "SESION_VENCIDA") onCourierChange(null) }
            .getOrNull() ?: mine
        val fresh = if (courier.isAvailable) runCatching { api.availableJobs(location?.first, location?.second) }.getOrNull() ?: available else emptyList()
        diff(fresh, newMine)
        mine = newMine
        available = fresh
    }

    LaunchedEffect(Unit) {
        photoUrl = api.myPhotoUrl()
        loadEarnings()
    }
    // Al día cada 15 segundos (el turno en segundo plano avisa con la app cerrada).
    LaunchedEffect(courier.isAvailable) {
        while (true) {
            refresh()
            delay(15_000)
        }
    }

    val openJob = mine.firstOrNull { it.id == openJobId }
    if (openJob != null) {
        BackHandler { openJobId = null }
        CourierJobDetail(openJob, api, text, onBack = { openJobId = null }) { newId, message ->
            scope.launch {
                refresh()
                loadEarnings()
                if (newId != null) openJobId = newId
                message?.takeIf { it.isNotBlank() }?.let { notice(it) }
                if (mine.none { it.id == openJobId }) openJobId = null
            }
        }
        return
    }
    BackHandler { onNavigate(null) }

    fun toggleShift() {
        busy = true
        scope.launch {
            val on = !courier.isAvailable
            val location = lastLocation(context)
            runCatching { api.setAvailability(on, location?.first, location?.second) }
                .onSuccess { updated ->
                    onCourierChange(updated)
                    if (on) api.shiftConfig()?.let(onStartShift) else onStopShift()
                }
                .onFailure { notice(it.message.orEmpty()) }
            busy = false
        }
    }

    Scaffold(
        containerColor = Paper,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                val colors = NavigationBarItemDefaults.colors(selectedIconColor = BrandOrange, selectedTextColor = BrandOrange, indicatorColor = BrandOrange.copy(alpha = 0.12f))
                listOf(
                    Triple(CourierTab.AVAILABLE, text.tabAvailable, Icons.Outlined.Inventory2),
                    Triple(CourierTab.MINE, text.tabMine, Icons.AutoMirrored.Rounded.DirectionsBike),
                    Triple(CourierTab.ACTIVITY, text.activity, Icons.Outlined.Notifications),
                    Triple(CourierTab.HISTORY, text.history, Icons.Outlined.History),
                    Triple(CourierTab.PROFILE, text.profile, Icons.Outlined.Person),
                ).forEach { (item, label, icon) ->
                    val badge = when (item) {
                        CourierTab.AVAILABLE -> if (courier.isAvailable) available.size else 0
                        CourierTab.MINE -> mine.size
                        CourierTab.ACTIVITY -> unseen
                        else -> 0
                    }
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = {
                            tab = item
                            if (item == CourierTab.ACTIVITY) unseen = 0
                        },
                        icon = { if (badge > 0) BadgedBox(badge = { Badge { Text("$badge") } }) { Icon(icon, null) } else Icon(icon, null) },
                        label = { Text(label, maxLines = 1) },
                        colors = colors,
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.fillMaxSize()) {
                val title = when (tab) {
                    CourierTab.AVAILABLE -> "${text.tabAvailable} · ${place.flag} ${place.countryName}"
                    CourierTab.MINE -> text.tabMine
                    CourierTab.ACTIVITY -> text.activity
                    CourierTab.HISTORY -> text.history
                    CourierTab.PROFILE -> text.profile
                }
                CourierTopBar(title, text.language, onNavigate)
                when (tab) {
                    CourierTab.AVAILABLE -> LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Tarjeta del domiciliario: foto, nombre, estado e interruptor del turno.
                        item {
                            Card {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Box {
                                        RemoteImage(photoUrl, Modifier.size(56.dp).clip(CircleShape), Icons.Outlined.Person)
                                        if (courier.isAvailable) {
                                            Box(Modifier.align(Alignment.BottomEnd).size(14.dp).clip(CircleShape).background(Color.White).padding(2.dp).clip(CircleShape).background(BrandGreen))
                                        }
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(courier.firstName.ifBlank { courier.fullName }, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                                        Text(if (courier.isAvailable) text.online else text.offline, fontSize = 16.sp, color = if (courier.isAvailable) BrandGreen else InkMuted)
                                    }
                                    Switch(
                                        checked = courier.isAvailable,
                                        onCheckedChange = { if (!busy && !courier.isSuspended) toggleShift() },
                                        enabled = !courier.isSuspended,
                                        colors = SwitchDefaults.colors(checkedTrackColor = BrandGreen),
                                    )
                                }
                                Text(if (courier.isAvailable) text.onlineHint else text.offlineHint, fontSize = 14.sp, color = InkMuted)
                                if (courier.isSuspended) Text(text.suspended, color = SaleRed, fontSize = 14.sp)
                            }
                        }
                        // Ganancias de hoy y de los últimos 7 días.
                        earnings?.let { (count, today, week) ->
                            item {
                                Card {
                                    Row {
                                        Column(Modifier.weight(1f)) {
                                            Text(text.earnedToday, fontSize = 14.sp, color = InkMuted)
                                            Text(Money.format(today), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
                                            Text(text.deliveriesCount(count), fontSize = 13.sp, color = InkMuted)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(text.earnedWeek, fontSize = 14.sp, color = InkMuted)
                                            Text(Money.format(week), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Row(verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text(text.availableNear, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.NearMe, null, tint = BrandGreen, modifier = Modifier.size(16.dp))
                                        Text(if (es) "en ${place.city ?: "tu ciudad"}" else "in ${place.city ?: "your city"}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = BrandGreen)
                                    }
                                }
                                Text(text.availableCount(available.size), fontSize = 15.sp, color = InkMuted, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                        when {
                            !courier.isAvailable -> item { EmptyCard(Icons.Rounded.PowerSettingsNew, text.offlineTitle, text.offlineBody, text.goOnline) { toggleShift() } }
                            available.isEmpty() -> item { EmptyCard(Icons.Outlined.NotificationsActive, text.waitingTitle, text.noAvailable) }
                            else -> items(available, key = { it.kind + it.id }) { job ->
                                JobCard(job, text) {
                                    Button(
                                        enabled = !busy,
                                        onClick = {
                                            busy = true
                                            scope.launch {
                                                val location = lastLocation(context)
                                                runCatching { api.take(job, location?.first, location?.second) }
                                                    .onSuccess {
                                                        notice(text.taken)
                                                        refresh()
                                                        tab = CourierTab.MINE
                                                    }
                                                    .onFailure { notice(it.message.orEmpty()); refresh() }
                                                busy = false
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) { Text(text.take) }
                                }
                            }
                        }
                    }
                    CourierTab.MINE -> if (mine.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyCard(Icons.AutoMirrored.Rounded.DirectionsBike, text.noMineTitle, text.noMineBody, text.seeAvailable) { tab = CourierTab.AVAILABLE }
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(mine, key = { it.kind + it.id }) { job ->
                                Box(Modifier.clickable { openJobId = job.id }) {
                                    JobCard(job, text) { Text(phaseLabel(job, text), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = BrandGreen) }
                                }
                            }
                        }
                    }
                    CourierTab.ACTIVITY -> if (activity.isEmpty()) {
                        Box(Modifier.padding(16.dp)) { EmptyCard(Icons.Outlined.NotificationsActive, text.noActivityTitle, text.noActivityBody) }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp)) {
                            item {
                                Column(Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White)) {
                                    activity.forEach { event ->
                                        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Box(Modifier.padding(top = 5.dp).size(10.dp).clip(CircleShape).background(event.tone))
                                            Text(event.text, fontSize = 15.sp, color = Ink, modifier = Modifier.weight(1f))
                                            Text(
                                                java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(event.at)),
                                                fontSize = 12.sp,
                                                color = InkMuted,
                                            )
                                        }
                                        HorizontalDivider(Modifier.padding(start = 36.dp), color = Color.Black.copy(alpha = 0.06f))
                                    }
                                }
                            }
                        }
                    }
                    CourierTab.HISTORY -> CourierHistoryScreen(api, text)
                    CourierTab.PROFILE -> CourierProfile(courier, photoUrl, text) {
                        scope.launch {
                            onStopShift()
                            api.logout()
                            onCourierChange(null)
                        }
                    }
                }
            }
            app.ventas365.SupportFloatingButton(text.language, BrandGreen, Modifier.align(Alignment.BottomEnd).padding(16.dp))
        }
    }
}

/** En qué paso va un pedido del domiciliario. */
private fun phaseLabel(job: CourierJob, text: CourierText): String = when (job.phase) {
    JobPhase.PICKUP -> text.stepPickup
    JobPhase.LEAVE -> text.stepLeave
    JobPhase.DELIVER -> text.stepDeliver
}

/** Estado vacío: ícono en círculo verde claro, título, texto y acción opcional. */
@Composable
private fun EmptyCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(BrandGreenTint), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = BrandGreen, modifier = Modifier.size(30.dp))
        }
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center)
        Text(body, fontSize = 15.sp, color = InkMuted, textAlign = TextAlign.Center)
        if (action != null && onAction != null) {
            Button(onClick = onAction, colors = ButtonDefaults.buttonColors(containerColor = BrandGreen)) { Text(action) }
        }
    }
}

@Composable
private fun JobCard(job: CourierJob, text: CourierText, actions: @Composable () -> Unit) {
    Card {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RemoteImage(job.store.logoUrl, Modifier.size(44.dp).clip(CircleShape), Icons.Outlined.Storefront)
            Column(Modifier.weight(1f)) {
                Text("${job.store.name.titleCase()} ${job.numberLabel}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Text(listOfNotNull(job.address, job.customerCity).joinToString(", "), fontSize = 13.sp, color = InkMuted, maxLines = 2)
            }
            if ((job.customerMessages ?: 0) > 0) {
                BadgedBox(badge = { Badge { Text("${job.customerMessages}") } }) { Icon(Icons.AutoMirrored.Rounded.Chat, null, tint = BrandGreen) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            job.deliveryFee?.let { Chip("${text.fee} ${Money.format(it)}", BrandGreen) }
            job.cashToCollect?.let { Chip("${text.cash} ${Money.format(it)}", BrandOrange) }
            job.distanceKm?.let { Chip("%.1f km".format(it), InkMuted) }
        }
        job.itemsCount?.let { Text("${it.toInt()} ${text.items}", fontSize = 13.sp, color = InkMuted) }
        actions()
    }
}

@Composable
private fun Chip(label: String, tint: Color) {
    Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tint, modifier = Modifier.clip(RoundedCornerShape(50)).background(tint.copy(alpha = 0.1f)).padding(horizontal = 10.dp, vertical = 5.dp))
}

/** Un pedido en curso, paso a paso: recoger con el código de la tienda, salir, entregar con el código del cliente. */
@Composable
private fun CourierJobDetail(job: CourierJob, api: CourierApi, text: CourierText, onBack: () -> Unit, onChanged: (newId: String?, message: String?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var pickupCode by remember(job.id) { mutableStateOf("") }
    var customerCode by remember(job.id) { mutableStateOf("") }
    var receivedBy by remember(job.id) { mutableStateOf("") }
    var note by remember(job.id) { mutableStateOf("") }
    var photo by remember(job.id) { mutableStateOf<Bitmap?>(null) }
    var showChat by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap -> if (bitmap != null) photo = bitmap }

    fun run(success: String, action: suspend () -> String?) {
        busy = true
        error = null
        scope.launch {
            runCatching { action() }
                .onSuccess { newId -> onChanged(newId, success) }
                .onFailure { error = it.message }
            busy = false
        }
    }

    fun open(uri: String) = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri))) }

    Column(Modifier.fillMaxSize().background(Paper)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Ink) }
            Text("${job.store.name.titleCase()} ${job.numberLabel}", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.weight(1f))
            IconButton(onClick = { showChat = true }) { Icon(Icons.AutoMirrored.Rounded.Chat, text.chat, tint = BrandGreen) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            JobCard(job, text) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val destination = if (job.phase == JobPhase.PICKUP) {
                        job.store.lat?.let { lat -> job.store.lng?.let { "google.navigation:q=$lat,$it" } } ?: "geo:0,0?q=" + Uri.encode(listOfNotNull(job.store.address, job.store.city).joinToString(", "))
                    } else {
                        job.destLat?.let { lat -> job.destLng?.let { "google.navigation:q=$lat,$it" } } ?: "geo:0,0?q=" + Uri.encode(listOfNotNull(job.address, job.customerCity).joinToString(", "))
                    }
                    OutlinedButton(onClick = { open(destination) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Directions, null, modifier = Modifier.size(18.dp))
                        Text(" ${text.directions}")
                    }
                    val phone = if (job.phase == JobPhase.PICKUP) job.store.phone else job.customerPhone
                    if (!phone.isNullOrBlank()) {
                        OutlinedButton(onClick = { open("tel:$phone") }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Phone, null, modifier = Modifier.size(18.dp))
                            Text(" " + if (job.phase == JobPhase.PICKUP) text.callStore else text.callCustomer, maxLines = 1)
                        }
                    }
                }
            }
            job.customerName?.let { Text(it, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink) }
            job.instructions?.takeIf { it.isNotBlank() }?.let { Text("${text.instructions}: $it", fontSize = 14.sp, color = InkMuted) }
            job.items?.takeIf { it.isNotEmpty() }?.let { list ->
                Card { list.forEach { Text("${it.quantity.toInt()} × ${it.description}", fontSize = 14.sp, color = Ink) } }
            }

            Card {
                Text(
                    when (job.phase) {
                        JobPhase.PICKUP -> text.stepPickup
                        JobPhase.LEAVE -> text.stepLeave
                        JobPhase.DELIVER -> text.stepDeliver
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                when (job.phase) {
                    JobPhase.PICKUP -> {
                        Text(text.pickupHint, fontSize = 14.sp, color = InkMuted)
                        Field(pickupCode, text.storeCode, KeyboardType.Number) { pickupCode = it.filter(Char::isDigit).take(4) }
                        Button(
                            enabled = !busy && pickupCode.length == 4,
                            onClick = { run(text.pickedUp) { api.confirmPickup(job, pickupCode) } },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(text.confirmPickup) }
                        TextButton(onClick = { run("") { api.release(job); null } }, enabled = !busy) { Text(text.release, color = SaleRed) }
                    }
                    JobPhase.LEAVE -> Button(
                        enabled = !busy,
                        onClick = { run(text.started) { api.startDelivery(job); null } },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(text.startDelivery) }
                    JobPhase.DELIVER -> {
                        job.cashToCollect?.let { Text("${text.cash}: ${Money.format(it)}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BrandOrange) }
                        Text(text.customerCodeHint, fontSize = 13.sp, color = InkMuted)
                        Field(customerCode, text.customerCode, KeyboardType.Number) { customerCode = it.filter(Char::isDigit).take(4) }
                        TextButton(onClick = {
                            scope.launch { info = runCatching { text.codeSent(api.resendCode(job)) }.getOrElse { it.message } }
                        }) { Text(text.resendCode, color = BrandGreen) }
                        info?.let { Text(it, fontSize = 13.sp, color = BrandGreen) }
                        Field(receivedBy, text.receivedBy) { receivedBy = it }
                        Field(note, text.note) { note = it }
                        photo?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp))) }
                        OutlinedButton(onClick = { camera.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.PhotoCamera, null, modifier = Modifier.size(18.dp))
                            Text(" " + if (photo == null) text.addPhoto else text.changePhoto)
                        }
                        val ready = customerCode.length == 4 && note.isNotBlank() && photo != null
                        if (!ready) Text(text.missing, fontSize = 13.sp, color = InkMuted)
                        Button(
                            enabled = !busy && ready,
                            onClick = {
                                val bitmap = photo ?: return@Button
                                run(text.finished) {
                                    val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
                                    api.complete(job, customerCode, receivedBy.trim(), note.trim(), Base64.encodeToString(bytes, Base64.NO_WRAP))
                                    null
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        ) { Text(text.finish) }
                    }
                }
                error?.let { Text(it, color = SaleRed, fontSize = 14.sp) }
                if (busy) CircularProgressIndicator(color = BrandGreen, modifier = Modifier.size(24.dp))
            }
        }
    }
    if (showChat) CourierChatDialog(job, api, text) { showChat = false }
}

@Composable
private fun CourierChatDialog(job: CourierJob, api: CourierApi, text: CourierText, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var messages by remember { mutableStateOf<List<CourierChatMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    LaunchedEffect(job.id) {
        while (true) {
            runCatching { api.messages(job) }.onSuccess { messages = it }
            delay(8_000)
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(text.chat) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(messages, key = { it.id }) { message ->
                        val mineMessage = message.sender == "courier"
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mineMessage) Arrangement.End else Arrangement.Start) {
                            Column(
                                Modifier.clip(RoundedCornerShape(14.dp)).background(if (mineMessage) BrandGreenTint else Color(0xFFF1F0EC)).padding(10.dp),
                            ) {
                                message.senderName?.takeIf { !mineMessage }?.let { Text(it, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkMuted) }
                                message.body?.let { Text(it, fontSize = 15.sp, color = Ink) }
                                message.imageUrl?.let { RemoteImage(it, Modifier.size(160.dp).clip(RoundedCornerShape(10.dp))) }
                                Text(OrderDate.short(message.createdAt, text.language), fontSize = 11.sp, color = InkMuted, textAlign = TextAlign.End)
                            }
                        }
                    }
                }
                Field(draft, text.write) { draft = it }
            }
        },
        confirmButton = {
            TextButton(enabled = draft.isNotBlank(), onClick = {
                val body = draft.trim()
                draft = ""
                scope.launch { runCatching { api.send(job, body) }.onSuccess { messages = it } }
            }) { Text(text.send) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(text.close) } },
    )
}

@Composable
private fun CourierHistoryScreen(api: CourierApi, text: CourierText) {
    var history by remember { mutableStateOf<CourierHistory?>(null) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    suspend fun load() {
        runCatching { api.history() }.onSuccess { history = it; failed = false }.onFailure { failed = true }
    }
    LaunchedEffect(Unit) { load() }
    val current = history
    when {
        failed -> CenteredMessage(text.noHistory, action = text.retry) { scope.launch { load() } }
        current == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BrandGreen) }
        else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Card {
                    Row {
                        Stat(text.today, "${current.today}", Modifier.weight(1f))
                        Stat(text.deliveries, "${current.total}", Modifier.weight(1f))
                    }
                    Row {
                        Stat(text.earnings, Money.format(current.fees), Modifier.weight(1f))
                        Stat(text.tips, Money.format(current.tips), Modifier.weight(1f))
                    }
                    current.rating?.let { Text("★ %.1f (%d)".format(it, current.ratingsCount), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink) }
                }
            }
            if (current.rows.isEmpty()) item { Text(text.noHistory, color = InkMuted) }
            items(current.rows, key = { it.id }) { row ->
                Card {
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text("${row.storeName.titleCase()} ${row.orderNumber?.let { "#%04d".format(it) } ?: ""}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                            Text(OrderDate.short(row.deliveredAt, text.language), fontSize = 13.sp, color = InkMuted)
                            row.stars?.let { Text("★".repeat(it), color = BrandOrange) }
                        }
                        Text(Money.format((row.deliveryFee ?: 0.0) + (row.tip ?: 0.0)), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = BrandGreen)
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, fontSize = 13.sp, color = InkMuted)
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

@Composable
private fun CourierProfile(courier: Courier, photoUrl: String?, text: CourierText, onSignOut: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card {
            RemoteImage(photoUrl, Modifier.size(88.dp).clip(CircleShape), Icons.Outlined.Person)
            Text(courier.fullName, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            courier.email?.let { Text(it, fontSize = 14.sp, color = InkMuted) }
            courier.phone?.let { Text(it, fontSize = 14.sp, color = InkMuted) }
            courier.city?.let { Text(it, fontSize = 14.sp, color = InkMuted) }
            val vehicle = listOfNotNull(courier.vehicleType, courier.vehicleBrand, courier.vehicleColor, courier.vehiclePlate).filter { it.isNotBlank() }
            if (vehicle.isNotEmpty()) Text("${text.vehicle}: ${vehicle.joinToString(" · ")}", fontSize = 14.sp, color = Ink)
        }
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) { Text(text.signOut, color = SaleRed) }
    }
}
