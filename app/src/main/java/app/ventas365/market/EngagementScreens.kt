package app.ventas365.market

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ventas365.AppLanguage
import app.ventas365.ui.theme.BrandGreen
import app.ventas365.ui.theme.BrandGreenTint
import app.ventas365.ui.theme.BrandOrange
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class EngagementText(val language: AppLanguage) {
    private fun pick(es: String, en: String) = if (language == AppLanguage.ES) es else en
    val chat get() = pick("Chat del pedido", "Order chat")
    val write get() = pick("Escribe un mensaje", "Write a message")
    val send get() = pick("Enviar", "Send")
    val close get() = pick("Cerrar", "Close")
    val cancel get() = pick("Cancelar", "Cancel")
    val noMessages get() = pick("Aún no hay mensajes. Escríbele a la tienda o al domiciliario.", "No messages yet. Write to the store or the courier.")
    val rateCourier get() = pick("Calificar al domiciliario", "Rate the courier")
    val rateStore get() = pick("Calificar la tienda", "Rate the store")
    val comment get() = pick("Comentario (opcional)", "Comment (optional)")
    val thanks get() = pick("¡Gracias por calificar!", "Thanks for your rating!")
    val sendProof get() = pick("Enviar comprobante de pago", "Send payment proof")
    val method get() = pick("Medio de pago", "Payment method")
    val amount get() = pick("Valor pagado", "Amount paid")
    val note get() = pick("Nota (opcional)", "Note (optional)")
    val photo get() = pick("Foto del comprobante", "Proof photo")
    val choosePhoto get() = pick("Elegir foto", "Choose photo")
    val photoReady get() = pick("Foto lista", "Photo ready")
    val proofSent get() = pick("Comprobante enviado. La tienda lo revisará.", "Proof sent. The store will review it.")
    val myProofs get() = pick("Mis comprobantes", "My payment proofs")
    val noProofs get() = pick("Aún no has enviado comprobantes.", "You haven't sent any proofs yet.")
    fun proofStatus(status: String) = when (status) {
        "aprobado", "aceptado" -> pick("Aprobado", "Approved")
        "rechazado" -> pick("Rechazado", "Rejected")
        else -> pick("En revisión", "Under review")
    }
    val claim get() = pick("Hacer un reclamo", "Report a problem")
    val claimTitle get() = pick("Reclamo del pedido", "Order claim")
    val claimHint get() = pick("Cuéntale a la tienda qué pasó con tu pedido. Puedes adjuntar fotos.", "Tell the store what happened with your order. You can attach photos.")
    val claimBody get() = pick("¿Qué pasó?", "What happened?")
    val addPhotos get() = pick("Adjuntar fotos", "Attach photos")
    fun photos(count: Int) = pick("$count foto(s)", "$count photo(s)")
    val sendClaim get() = pick("Enviar reclamo", "Send claim")
    val reply get() = pick("Responder", "Reply")
    val acceptSolution get() = pick("Aceptar la solución", "Accept the solution")
    fun claimStatus(status: String) = when (status) {
        "abierto" -> pick("Abierto", "Open")
        "respondido" -> pick("La tienda respondió", "The store replied")
        "resuelto", "aceptado" -> pick("Resuelto", "Resolved")
        "cerrado" -> pick("Cerrado", "Closed")
        else -> status
    }
    val you get() = pick("Tú", "You")
    val store get() = pick("Tienda", "Store")
    val error get() = pick("No se pudo enviar. Intenta de nuevo.", "Couldn't send. Please try again.")
    val billing get() = pick("Datos de facturación", "Billing details")
    val billingHint get() = pick("Cada pedido nuevo los lleva para que el comercio facture a ese nombre.", "Each new order carries them so the store invoices to that name.")
    val fullName get() = pick("Nombre completo o razón social", "Full name or company name")
    val documentType get() = pick("Tipo de identificación", "ID type")
    val documentNumber get() = pick("Número de identificación", "ID number")
    val nitHint get() = pick("Escribe el NIT sin el dígito de verificación; lo calculamos.", "Enter the NIT without the check digit; we calculate it.")
    val address get() = pick("Dirección", "Address")
    val city get() = pick("Ciudad", "City")
    val department get() = pick("Departamento (opcional)", "State (optional)")
    val email get() = pick("Correo para la factura", "Email for the invoice")
    val save get() = pick("Guardar", "Save")
    val saved get() = pick("Tus datos de facturación se guardaron.", "Your billing details were saved.")
    val changePhoto get() = pick("Cambiar foto", "Change photo")
}

private val QR_METHODS = listOf(PaymentMethodKind.NEQUI, PaymentMethodKind.DAVIPLATA, PaymentMethodKind.LLAVE)

/** Chat del pedido con la tienda y el domiciliario (se actualiza cada 8 segundos). */
@Composable
fun OrderChatDialog(state: MarketState, target: ChatTarget, onClose: () -> Unit) {
    val text = EngagementText(state.language)
    val token = state.session.token ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var photo by remember { mutableStateOf<ByteArray?>(null) }
    var sending by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { photo = jpegFromUri(context, uri) }
    }
    LaunchedEffect(target) {
        while (true) {
            runCatching { EngagementApi.chat(token, target) }.getOrNull()?.messages?.let { messages = it }
            delay(8_000)
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(text.chat) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (messages.isEmpty()) Text(text.noMessages, color = InkMuted, fontSize = 14.sp)
                LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(messages, key = { it.id }) { message ->
                        val mine = message.sender == "customer"
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                            Column(Modifier.clip(RoundedCornerShape(14.dp)).background(if (mine) BrandGreenTint else Color(0xFFF1F0EC)).padding(10.dp)) {
                                if (!mine) Text(message.senderName ?: message.sender, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
                                message.body?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = 15.sp, color = Ink) }
                                message.imageUrl?.let { RemoteImage(it, Modifier.size(160.dp).clip(RoundedCornerShape(10.dp))) }
                                Text(OrderDate.short(message.createdAt, state.language), fontSize = 11.sp, color = InkMuted)
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { Field(draft, text.write) { draft = it } }
                    IconButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Rounded.AddPhotoAlternate, text.addPhotos, tint = if (photo != null) BrandGreen else Ink)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !sending && (draft.isNotBlank() || photo != null), onClick = {
                sending = true
                val body = draft.trim()
                scope.launch {
                    runCatching { EngagementApi.sendChat(token, target, body, photo) }.getOrNull()?.messages?.let {
                        messages = it
                        draft = ""
                        photo = null
                    }
                    sending = false
                }
            }) { Text(text.send) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(text.close) } },
    )
}

/** Estrellas y comentario. */
@Composable
fun RatingDialog(title: String, language: AppLanguage, onClose: () -> Unit, onSubmit: suspend (Int, String) -> Boolean) {
    val text = EngagementText(language)
    val scope = rememberCoroutineScope()
    var stars by remember { mutableStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row {
                    (1..5).forEach { value ->
                        Icon(
                            if (value <= stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            null,
                            tint = BrandOrange,
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(50)).clickable { stars = value },
                        )
                    }
                }
                Field(comment, text.comment) { comment = it }
                if (failed) Text(text.error, color = SaleRed)
            }
        },
        confirmButton = {
            TextButton(enabled = !working, onClick = {
                working = true
                scope.launch {
                    val ok = onSubmit(stars, comment.trim())
                    working = false
                    if (ok) onClose() else failed = true
                }
            }) { Text(text.send) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(text.cancel) } },
    )
}

/** Enviar el comprobante de un pago por Nequi, Daviplata o Llave Bre-B. */
@Composable
fun SendProofDialog(state: MarketState, purchase: CustomerPurchase, onClose: (sent: Boolean) -> Unit) {
    val text = EngagementText(state.language)
    val token = state.session.token ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var method by remember { mutableStateOf(PaymentMethodKind.from(purchase.paymentMethod)?.takeIf { it.isQr } ?: PaymentMethodKind.NEQUI) }
    var amount by remember { mutableStateOf(Math.round(purchase.total).toString()) }
    var note by remember { mutableStateOf("") }
    var photo by remember { mutableStateOf<ByteArray?>(null) }
    var working by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { photo = jpegFromUri(context, uri) }
    }
    AlertDialog(
        onDismissRequest = { onClose(false) },
        title = { Text(text.sendProof) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text.method, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                QR_METHODS.forEach { kind -> Choice(kind.label(state.language), method == kind) { method = kind } }
                Field(amount, text.amount, KeyboardType.Number) { amount = it.filter(Char::isDigit) }
                Field(note, text.note) { note = it }
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                    Text(" " + if (photo == null) text.choosePhoto else text.photoReady)
                }
                error?.let { Text(it, color = SaleRed) }
            }
        },
        confirmButton = {
            TextButton(enabled = !working && photo != null, onClick = {
                val jpeg = photo ?: return@TextButton
                working = true
                scope.launch {
                    val response = runCatching {
                        EngagementApi.submitProof(token, purchase.storeId, method.raw, purchase.kind, purchase.id, amount.toDoubleOrNull(), note.trim(), jpeg)
                    }.getOrNull()
                    working = false
                    if (response?.success == true) onClose(true) else error = response?.error ?: text.error
                }
            }) { Text(text.send) }
        },
        dismissButton = { TextButton(onClick = { onClose(false) }) { Text(text.cancel) } },
    )
}

/** Reclamo de un pedido: hilo con la tienda (respuestas, fotos, aceptar la solución) o el formulario para abrirlo. */
@Composable
fun ClaimScreen(purchase: CustomerPurchase, state: MarketState) {
    val text = EngagementText(state.language)
    val token = state.session.token
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var claim by remember { mutableStateOf<OrderClaim?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var body by remember { mutableStateOf("") }
    var photos by remember { mutableStateOf<List<ByteArray>>(emptyList()) }
    var working by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(4)) { uris ->
        scope.launch { photos = (photos + uris.mapNotNull { jpegFromUri(context, it) }).take(4) }
    }
    LaunchedEffect(purchase.id) {
        if (token != null) {
            claim = runCatching { EngagementApi.myClaims(token) }.getOrNull()?.firstOrNull { it.orderId == purchase.id }
            claim?.takeIf { !it.seen }?.let { EngagementApi.markClaimsSeen(token, listOf(it.id)) }
        }
        loaded = true
    }

    Column(Modifier.fillMaxSize()) {
        InnerTopBar(text.claimTitle, state)
        val current = claim
        if (!loaded || token == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BrandOrange) }
            return@Column
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${purchase.storeName.titleCase()} ${purchase.numberLabel}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
            if (current == null) {
                Text(text.claimHint, fontSize = 14.sp, color = InkMuted)
            } else {
                Text(text.claimStatus(current.status), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = BrandOrange)
                current.messages.forEach { message ->
                    val mine = message.author == "customer" || message.author == "cliente"
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (mine) BrandGreenTint else Color.White).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(if (mine) text.you else text.store, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
                        Text(message.body, fontSize = 15.sp, color = Ink)
                        message.attachments.mapNotNull { it.url }.forEach { RemoteImage(it, Modifier.size(140.dp).clip(RoundedCornerShape(10.dp))) }
                        Text(OrderDate.short(message.createdAt, state.language), fontSize = 11.sp, color = InkMuted)
                    }
                }
            }
            val open = current == null || current.status !in setOf("resuelto", "cerrado", "aceptado")
            if (open) {
                Field(body, if (current == null) text.claimBody else text.reply) { body = it }
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                    Text(" " + if (photos.isEmpty()) text.addPhotos else text.photos(photos.size))
                }
                error?.let { Text(it, color = SaleRed) }
                Button(
                    enabled = !working && body.isNotBlank(),
                    onClick = {
                        working = true
                        error = null
                        scope.launch {
                            val response = runCatching {
                                if (current == null) EngagementApi.createClaim(token, purchase.kind, purchase.id, body.trim(), photos)
                                else EngagementApi.replyClaim(token, current.id, body.trim(), photos)
                            }.getOrNull()
                            working = false
                            if (response?.success == true) {
                                claim = response.claim ?: claim
                                body = ""
                                photos = emptyList()
                            } else {
                                error = response?.error ?: text.error
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(if (current == null) text.sendClaim else text.reply) }
                if (current != null && current.status == "respondido") {
                    OutlinedButton(onClick = {
                        scope.launch { runCatching { EngagementApi.acceptClaim(token, current.id) }.getOrNull()?.claim?.let { claim = it } }
                    }, modifier = Modifier.fillMaxWidth()) { Text(text.acceptSolution, color = BrandGreen) }
                }
            }
        }
    }
}

/** Mis comprobantes de pago y la respuesta de cada tienda. */
@Composable
fun PaymentProofsScreen(state: MarketState) {
    val text = EngagementText(state.language)
    var proofs by remember { mutableStateOf<List<PaymentProof>?>(null) }
    LaunchedEffect(Unit) {
        val token = state.session.token ?: return@LaunchedEffect
        proofs = runCatching { EngagementApi.paymentProofs(token) }.getOrDefault(emptyList())
        EngagementApi.markProofsSeen(token)
    }
    Column(Modifier.fillMaxSize()) {
        InnerTopBar(text.myProofs, state)
        val list = proofs
        when {
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BrandOrange) }
            list.isEmpty() -> CenteredMessage(text.noProofs)
            else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list, key = { it.id }) { proof ->
                    Card {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            RemoteImage(proof.fileUrl, Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
                            Column(Modifier.weight(1f)) {
                                Text("${proof.stores?.name?.titleCase().orEmpty()} ${proof.orderNumber?.let { "#%04d".format(it) } ?: ""}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                                Text("${PaymentMethodKind.from(proof.method)?.label(state.language) ?: proof.method} · ${proof.amount?.let { Money.format(it) } ?: ""}", fontSize = 13.sp, color = InkMuted)
                                Text(OrderDate.short(proof.createdAt, state.language), fontSize = 12.sp, color = InkMuted)
                            }
                            Text(
                                text.proofStatus(proof.status),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (proof.status) {
                                    "rechazado" -> SaleRed
                                    "aprobado", "aceptado" -> BrandGreen
                                    else -> BrandOrange
                                },
                            )
                        }
                        proof.rejectionReason?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = 13.sp, color = SaleRed) }
                    }
                }
            }
        }
    }
}

/** Datos de facturación de la cuenta (cada pedido los lleva). */
@Composable
fun BillingScreen(state: MarketState) {
    val text = EngagementText(state.language)
    val token = state.session.token
    val scope = rememberCoroutineScope()
    var billing by remember { mutableStateOf<BillingInfo?>(null) }
    var message by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var working by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val customer = state.session.customer
        billing = token?.let { EngagementApi.billing(it) } ?: BillingInfo(
            fullName = customer?.fullName.orEmpty(),
            documentNumber = customer?.documentNumber.orEmpty(),
            address = customer?.address.orEmpty(),
            city = customer?.city.orEmpty(),
            department = customer?.department,
            email = customer?.email.orEmpty(),
        )
    }
    Column(Modifier.fillMaxSize()) {
        InnerTopBar(text.billing, state)
        val current = billing
        if (current == null || token == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BrandOrange) }
            return@Column
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text.billingHint, fontSize = 14.sp, color = InkMuted)
            Field(current.fullName, text.fullName) { billing = current.copy(fullName = it) }
            Text(text.documentType, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("CC", "CE", "NIT", "PA", "TI", "PEP", "PPT").forEach { type ->
                    Segment(type, current.documentType == type) { billing = current.copy(documentType = type) }
                }
            }
            Field(current.documentNumber, text.documentNumber, KeyboardType.Number) { billing = current.copy(documentNumber = it) }
            if (current.documentType == "NIT") Text(text.nitHint, fontSize = 12.sp, color = InkMuted)
            Field(current.address, text.address) { billing = current.copy(address = it) }
            Field(current.city, text.city) { billing = current.copy(city = it) }
            Field(current.department.orEmpty(), text.department) { billing = current.copy(department = it.ifBlank { null }) }
            Field(current.email, text.email, KeyboardType.Email) { billing = current.copy(email = it) }
            message?.let { (body, ok) -> Text(body, color = if (ok) BrandGreen else SaleRed, fontSize = 14.sp) }
            Button(
                enabled = !working,
                onClick = {
                    working = true
                    scope.launch {
                        val problem = EngagementApi.saveBilling(token, current)
                        working = false
                        message = if (problem == null) text.saved to true else (if (problem == "network") text.error else problem) to false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(text.save) }
        }
    }
}
