package app.ventas365.market

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ventas365.AppLanguage
import app.ventas365.ui.theme.BrandGreen
import app.ventas365.ui.theme.BrandGreenTint
import app.ventas365.ui.theme.BrandOrange
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class OrderText(val language: AppLanguage) {
    private fun pick(es: String, en: String) = if (language == AppLanguage.ES) es else en
    val confirmTitle get() = pick("Confirmar pedido", "Confirm order")
    val yourOrder get() = pick("Tu pedido", "Your order")
    val receiveHow get() = pick("¿Cómo quieres recibir tu pedido?", "How would you like to receive it?")
    val pickup get() = pick("Recoger en tienda", "Store pickup")
    val delivery get() = pick("Domicilio", "Delivery")
    val signInToOrder get() = pick("Para poder comprar, entra con tu cuenta de cliente del Market.", "To place an order, sign in with your Market customer account.")
    val signIn get() = pick("Entrar a mi cuenta", "Sign in")
    val otherPerson get() = pick("¿Recibe otra persona?", "Is someone else receiving it?")
    val receiverName get() = pick("Nombre completo de quien recibe", "Receiver's full name")
    val receiverDocument get() = pick("Documento de quien recibe", "Receiver's ID number")
    val receiverPhone get() = pick("Celular de quien recibe", "Receiver's mobile")
    val deliveryData get() = pick("Datos de entrega", "Delivery details")
    val pickupCodeTitle get() = pick("Código de recogida", "Pickup code")
    val pickupCodeHint get() = pick("Díselo a la tienda cuando recojas tu pedido.", "Tell it to the store when you pick up your order.")
    val scheduleTitle get() = pick("Programar pedido", "Schedule order")
    val scheduleToggle get() = pick("Quiero programarlo para otro día", "I want to schedule it for another day")
    val scheduleClosed get() = pick("La tienda está cerrada: elige el día y la hora para programar tu pedido.", "The store is closed: choose the day and time to schedule your order.")
    val scheduleHint get() = pick("Desde mañana y hasta 14 días, dentro del horario de la tienda.", "From tomorrow up to 14 days, within store hours.")
    val scheduleNoSlots get() = pick("La tienda no atiende ese día. Elige otro.", "The store is closed that day. Pick another one.")
    fun scheduledFor(label: String) = pick("Programado para el $label", "Scheduled for $label")
    val myAddress get() = pick("Mi dirección registrada", "My registered address")
    val otherAddress get() = pick("Otra dirección", "Another address")
    val city get() = pick("Ciudad", "City")
    val address get() = pick("Dirección", "Address")
    val complement get() = pick("Apartamento, torre, indicaciones (opcional)", "Apartment, tower, notes (optional)")
    val saveAddress get() = pick("Guardar esta dirección en mi cuenta", "Save this address to my account")
    val payment get() = pick("Forma de pago", "Payment method")
    val paymentHint get() = pick("Elige cómo pagarás tu pedido. El pago se hace con la tienda.", "Choose how you'll pay. Payment is made with the store.")
    val send get() = pick("Confirmar pedido", "Place order")
    val total get() = pick("Total", "Total")
    val belowMinimum get() = pick("El pedido mínimo de esta tienda es", "This store's minimum order is")
    val loadError get() = pick("No pudimos cargar la tienda.", "We couldn't load the store.")
    val retry get() = pick("Reintentar", "Try again")
    val emptyOrder get() = pick("Este pedido ya no tiene productos.", "This order has no products left.")
    val genericError get() = pick("No se pudo enviar tu pedido. Intenta de nuevo.", "Your order couldn't be sent. Please try again.")
    val received get() = pick("¡Pedido enviado!", "Order sent!")
    val receivedBody get() = pick("La tienda recibió tu pedido. Te avisaremos cuando avance.", "The store received your order. We'll let you know as it moves along.")
    val share get() = pick("Compartir pedido", "Share order")
    val viewOrders get() = pick("Ver mis pedidos", "View my orders")
    val done get() = pick("Listo", "Done")
    val missingAddress get() = pick("Escribe la ciudad y la dirección de entrega.", "Enter the delivery city and address.")
    val missingReceiver get() = pick("Completa los datos de quien recibe.", "Fill in the receiver's details.")
    val missingSlot get() = pick("Elige el día y la hora del pedido programado.", "Choose the day and time for the scheduled order.")

    fun stage(stage: PurchaseStage) = when (stage) {
        PurchaseStage.SENT -> pick("Enviado a la tienda", "Sent to the store")
        PurchaseStage.ACCEPTED -> pick("Aceptado", "Accepted")
        PurchaseStage.PREPARING -> pick("Preparando", "Preparing")
        PurchaseStage.READY -> pick("Listo", "Ready")
        PurchaseStage.ON_THE_WAY -> pick("En camino", "On the way")
        PurchaseStage.DELIVERED -> pick("Entregado", "Delivered")
        PurchaseStage.COMPLETED -> pick("Completado", "Completed")
        PurchaseStage.CANCELLED -> pick("Cancelado", "Canceled")
    }
}

/** Horarios de un día de la tienda cada 30 minutos (0 = domingo, como el sitio). */
private fun slots(store: MarketStore, date: LocalDate): List<LocalTime> {
    val hours = store.businessHours ?: return emptyList()
    val index = date.dayOfWeek.value % 7
    val day = hours.getOrNull(index) ?: return emptyList()
    if (day.closed == true) return emptyList()
    val open = runCatching { LocalTime.parse(day.open) }.getOrNull() ?: return emptyList()
    val close = runCatching { LocalTime.parse(day.close) }.getOrNull() ?: return emptyList()
    val result = mutableListOf<LocalTime>()
    var time = open
    while (time.isBefore(close.minusMinutes(29)) && result.size < 48) {
        result += time
        time = time.plusMinutes(30)
    }
    return result
}

/** Confirmar pedido de una tienda: entrega o recogida, dirección, quién recibe, pago y programación. */
@Composable
fun OrderScreen(storeId: String, state: MarketState) {
    val text = OrderText(state.language)
    val session = state.session
    val cart = state.cart
    val scope = rememberCoroutineScope()
    val locale = if (state.language == AppLanguage.ES) Locale.forLanguageTag("es-CO") else Locale.US

    var store by remember(storeId) { mutableStateOf(state.home.storeById(storeId)) }
    var loadFailed by remember { mutableStateOf(false) }
    var methods by remember { mutableStateOf<List<PaymentMethodKind>>(emptyList()) }
    var addresses by remember { mutableStateOf<List<SavedAddress>>(emptyList()) }
    var orderType by rememberSaveable { mutableStateOf(OrderType.DELIVERY) }
    var method by remember { mutableStateOf<PaymentMethodKind?>(null) }
    var addressChoice by remember { mutableStateOf<String?>(null) } // id de dirección guardada o null = otra
    var city by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var complement by rememberSaveable { mutableStateOf("") }
    var saveNew by rememberSaveable { mutableStateOf(true) }
    var receivesOther by rememberSaveable { mutableStateOf(false) }
    var receiverName by rememberSaveable { mutableStateOf("") }
    var receiverDocument by rememberSaveable { mutableStateOf("") }
    var receiverPhone by rememberSaveable { mutableStateOf("") }
    var wantsSchedule by rememberSaveable { mutableStateOf(false) }
    var scheduleDay by remember { mutableStateOf<LocalDate?>(null) }
    var scheduleTime by remember { mutableStateOf<LocalTime?>(null) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var placed by remember { mutableStateOf<PlacedOrder?>(null) }

    LaunchedEffect(storeId, session.token) {
        coroutineScope {
            val storeTask = async { store ?: runCatching { MarketApi.store(storeId) }.getOrNull() }
            val qrTask = async { runCatching { MarketApi.enabledQrMethods(storeId) }.getOrDefault(emptySet()) }
            val loaded = storeTask.await()
            if (loaded == null) {
                loadFailed = true
                return@coroutineScope
            }
            store = loaded
            val allowed = MarketApi.countryPaymentCodes(loaded.countryIso ?: "CO")
            methods = PaymentMethodKind.available(loaded.countryIso, qrTask.await(), allowed)
            if (method == null || method !in methods) method = methods.firstOrNull()
            if (state.openStates[storeId] == null) runCatching { MarketApi.openStates() }.getOrNull()?.let { state.openStates.putAll(it) }
        }
        session.token?.let { token ->
            addresses = OrdersApi.addresses(token)
            if (addressChoice == null) addressChoice = (addresses.firstOrNull { it.isDefault } ?: addresses.firstOrNull())?.id
        }
    }

    val done = placed
    if (done != null) {
        OrderConfirmation(done, store, text, state)
        return
    }

    Column(Modifier.fillMaxSize()) {
        InnerTopBar(text.confirmTitle, state)
        val current = store
        val storeCart = cart.carts.firstOrNull { it.storeId == storeId }
        when {
            loadFailed -> CenteredMessage(text.loadError)
            current == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BrandOrange) }
            storeCart == null -> CenteredMessage(text.emptyOrder)
            !session.isSignedIn -> CenteredMessage(text.signInToOrder, action = text.signIn) {
                state.tab = HubTab.ACCOUNT
            }
            else -> {
                val closed = state.openStates[storeId] == false
                val scheduling = closed || wantsSchedule
                val minimum = current.minimumOrder ?: 0.0
                val below = minimum > 0 && storeCart.total < minimum
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Card {
                        Text(text.yourOrder, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text(current.displayName, fontSize = 14.sp, color = InkMuted)
                        storeCart.lines.forEach { line ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                RemoteImage(line.imageUrl, Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)))
                                Column(Modifier.weight(1f)) {
                                    Text("${line.quantity} × ${line.description}", fontSize = 14.sp, color = Ink)
                                    ExclusionNote(line, state.text)
                                }
                                Text(Money.format(line.subtotal, current.currencyCode), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                            }
                        }
                        Row {
                            Text(text.total, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                            Text(Money.format(storeCart.total, current.currencyCode), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                        }
                        if (below) Text("${text.belowMinimum} ${Money.format(minimum, current.currencyCode)}.", fontSize = 13.sp, color = SaleRed)
                    }

                    Card {
                        Text(text.receiveHow, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Segment(text.delivery, orderType == OrderType.DELIVERY, Modifier.weight(1f)) { orderType = OrderType.DELIVERY }
                            Segment(text.pickup, orderType == OrderType.PICKUP, Modifier.weight(1f)) { orderType = OrderType.PICKUP }
                        }
                    }

                    if (orderType == OrderType.DELIVERY) {
                        Card {
                            Text(text.deliveryData, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                            addresses.forEach { saved ->
                                Choice("${saved.label.ifBlank { text.myAddress }} · ${saved.address}, ${saved.city}", addressChoice == saved.id) { addressChoice = saved.id }
                            }
                            if (addresses.isEmpty() && !session.customer?.address.isNullOrBlank()) {
                                Choice("${text.myAddress} · ${session.customer?.address}, ${session.customer?.city.orEmpty()}", addressChoice == "profile") { addressChoice = "profile" }
                            }
                            Choice(text.otherAddress, addressChoice == null) { addressChoice = null }
                            if (addressChoice == null) {
                                Field(city, text.city) { city = it }
                                Field(address, text.address) { address = it }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(saveNew, { saveNew = it }, colors = CheckboxDefaults.colors(checkedColor = BrandGreen))
                                    Text(text.saveAddress, fontSize = 14.sp, color = Ink)
                                }
                            }
                            Field(complement, text.complement) { complement = it }
                        }
                    }

                    Card {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text.otherPerson, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Ink, modifier = Modifier.weight(1f))
                            Switch(receivesOther, { receivesOther = it }, colors = SwitchDefaults.colors(checkedTrackColor = BrandGreen))
                        }
                        if (receivesOther) {
                            Field(receiverName, text.receiverName) { receiverName = it }
                            Field(receiverDocument, text.receiverDocument, KeyboardType.Number) { receiverDocument = it }
                            Field(receiverPhone, text.receiverPhone, KeyboardType.Phone) { receiverPhone = it }
                        }
                    }

                    Card {
                        Text(text.scheduleTitle, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        if (closed) {
                            Text(text.scheduleClosed, fontSize = 13.sp, color = SaleRed)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text.scheduleToggle, fontSize = 14.sp, color = Ink, modifier = Modifier.weight(1f))
                                Switch(wantsSchedule, { wantsSchedule = it }, colors = SwitchDefaults.colors(checkedTrackColor = BrandGreen))
                            }
                        }
                        if (scheduling) {
                            Text(text.scheduleHint, fontSize = 13.sp, color = InkMuted)
                            val days = (1..14).map { LocalDate.now().plusDays(it.toLong()) }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(days) { day ->
                                    val label = "${day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)} ${day.dayOfMonth}"
                                    Segment(label, scheduleDay == day) {
                                        scheduleDay = day
                                        scheduleTime = null
                                    }
                                }
                            }
                            scheduleDay?.let { day ->
                                val times = slots(current, day)
                                if (times.isEmpty()) {
                                    Text(text.scheduleNoSlots, fontSize = 13.sp, color = SaleRed)
                                } else {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(times) { time ->
                                            Segment(time.format(DateTimeFormatter.ofPattern("h:mm a", locale)), scheduleTime == time) { scheduleTime = time }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Card {
                        Text(text.payment, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text(text.paymentHint, fontSize = 13.sp, color = InkMuted)
                        methods.forEach { kind -> Choice(kind.label(state.language), method == kind) { method = kind } }
                    }

                    error?.let { Text(it, color = SaleRed, fontSize = 14.sp, fontWeight = FontWeight.Medium) }

                    Button(
                        enabled = !submitting && !below && method != null,
                        onClick = {
                            val token = session.token ?: return@Button
                            val chosen = method ?: return@Button
                            // Dirección elegida (guardada, la del perfil u otra).
                            val saved = addresses.firstOrNull { it.id == addressChoice }
                            val profile = session.customer
                            val (resolvedCity, resolvedAddress) = when {
                                saved != null -> saved.city to saved.address
                                addressChoice == "profile" -> profile?.city.orEmpty() to profile?.address.orEmpty()
                                else -> city.trim() to address.trim()
                            }
                            if (orderType == OrderType.DELIVERY && (resolvedCity.isBlank() || resolvedAddress.isBlank())) {
                                error = text.missingAddress
                                return@Button
                            }
                            if (receivesOther && (receiverName.isBlank() || receiverDocument.isBlank() || receiverPhone.isBlank())) {
                                error = text.missingReceiver
                                return@Button
                            }
                            val day = scheduleDay
                            val time = scheduleTime
                            if (scheduling && (day == null || time == null)) {
                                error = text.missingSlot
                                return@Button
                            }
                            val scheduledIso = if (scheduling && day != null && time != null) {
                                day.atTime(time).atZone(ZoneId.systemDefault()).toOffsetDateTime().toString()
                            } else {
                                null
                            }
                            error = null
                            submitting = true
                            scope.launch {
                                val delivery = orderType == OrderType.DELIVERY
                                val response = runCatching {
                                    OrdersApi.placeOrder(
                                        token = token,
                                        storeId = storeId,
                                        lines = storeCart.lines,
                                        orderType = orderType,
                                        paymentMethod = chosen,
                                        city = if (delivery) resolvedCity else null,
                                        address = if (delivery) resolvedAddress else null,
                                        addressComplement = if (delivery) complement.trim().ifBlank { null } else null,
                                        receiverName = if (receivesOther) receiverName.trim() else null,
                                        receiverDocument = if (receivesOther) receiverDocument.trim() else null,
                                        receiverPhone = if (receivesOther) receiverPhone.trim() else null,
                                        scheduledFor = scheduledIso,
                                    )
                                }.getOrNull()
                                submitting = false
                                val order = response?.order
                                if (response?.success == true && order != null) {
                                    if (delivery && addressChoice == null && saveNew) {
                                        launch { OrdersApi.saveAddress(token, null, "", resolvedAddress, resolvedCity, current.department.orEmpty(), false) }
                                    }
                                    cart.clear(storeId)
                                    placed = order
                                } else {
                                    error = response?.error ?: text.genericError
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        if (submitting) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        } else {
                            Text(if (scheduling) text.scheduleTitle else text.send, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(Money.format(storeCart.total, current.currencyCode), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

/** "¡Pedido enviado!": número, código de recogida, programación y accesos. */
@Composable
private fun OrderConfirmation(order: PlacedOrder, store: MarketStore?, text: OrderText, state: MarketState) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Rounded.CheckCircle, null, tint = BrandGreen, modifier = Modifier.size(72.dp))
        Text(text.received, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(text.receivedBody, fontSize = 15.sp, color = InkMuted, textAlign = TextAlign.Center)
        if (order.numberLabel.isNotEmpty()) Text(order.numberLabel, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
        store?.let { Text(it.displayName, fontSize = 15.sp, color = Ink) }
        order.scheduledFor?.let { Text(text.scheduledFor(OrderDate.short(it, state.language)), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = BrandOrange) }
        order.pickupCode?.takeIf { it.isNotBlank() }?.let { code ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BrandGreenTint).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text.pickupCodeTitle, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = BrandGreen)
                Text(code, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Ink, letterSpacing = 6.sp)
                Text(text.pickupCodeHint, fontSize = 13.sp, color = InkMuted, textAlign = TextAlign.Center)
            }
        }
        Text("${text.total}: ${Money.format(order.total, store?.currencyCode)}", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        OutlinedButton(
            onClick = {
                val lines = order.items.joinToString("\n") { "${it.quantity} × ${it.description}" }
                val body = "${store?.displayName.orEmpty()} ${order.numberLabel}\n$lines\n${text.total}: ${Money.format(order.total, store?.currencyCode)}"
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body), text.share))
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(text.share) }
        OutlinedButton(
            onClick = {
                state.stacks.getValue(HubTab.CART).clear()
                state.tab = HubTab.ACCOUNT
                state.push(MarketRoute.MyOrders)
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(text.viewOrders) }
        Button(
            onClick = {
                state.stacks.getValue(HubTab.CART).clear()
                state.goHome()
            },
            colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text(text.done, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

@Composable
fun Segment(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(12.dp))
            .background(if (selected) BrandGreenTint else Color.White)
            .border(1.dp, if (selected) BrandGreen else Color.Black.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = if (selected) BrandGreen else Ink)
    }
}

@Composable
fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked, null, tint = if (selected) BrandGreen else InkMuted)
        Text(label, fontSize = 15.sp, color = Ink)
    }
}

@Composable
fun Field(value: String, label: String, keyboard: KeyboardType = KeyboardType.Text, password: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}
