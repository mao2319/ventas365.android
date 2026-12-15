package app.ventas365.market

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ventas365.data.Supabase
import app.ventas365.ui.theme.BrandGreen
import app.ventas365.ui.theme.BrandGreenDeep
import app.ventas365.ui.theme.BrandGreenTint
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import app.ventas365.ui.theme.Paper
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

// ---------- Enlaces y datos ----------

/**
 * Productos y pedidos compartidos del Market (mismos enlaces que el sitio y
 * iOS): un producto va con el enlace de su tienda (?producto=<código>) y un
 * pedido con un enlace corto (/c/<id>) que guarda solo códigos y cantidades;
 * precio, foto y stock se leen al abrirlo.
 */
object ShareLinks {
    private const val ORIGIN = "https://ventas365.app"

    fun product(storeId: String, code: String): String =
        Uri.parse("$ORIGIN/tiendas/$storeId").buildUpon().appendQueryParameter("producto", code).build().toString()

    fun cart(id: String): String = "$ORIGIN/c/$id"

    /** Lee un enlace de ventas365.app: producto o pedido compartido. */
    fun parse(uri: Uri?): MarketLink? {
        uri ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (host != "ventas365.app" && host != "www.ventas365.app") return null
        val parts = uri.pathSegments.filter { it != "en" }
        if (parts.size == 2 && parts[0] == "c") return MarketLink.Cart(parts[1])
        if (parts.size == 2 && parts[0] == "tiendas") {
            uri.getQueryParameter("carrito")?.let { return MarketLink.Cart(it) }
            return MarketLink.Store(parts[1], uri.getQueryParameter("producto"))
        }
        return null
    }

    /** WhatsApp con el mensaje listo (elige el contacto); si no está instalado, por la web. */
    fun openWhatsapp(context: Context, text: String) {
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text).setPackage(pkg)
            try {
                context.startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
            }
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?text=" + Uri.encode(text))))
        }
    }

    /** Hoja del sistema (Mensajes, Telegram, correo…). */
    fun openChooser(context: Context, title: String, text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text).putExtra(Intent.EXTRA_TITLE, title)
        runCatching { context.startActivity(Intent.createChooser(send, title)) }
    }
}

sealed interface MarketLink {
    data class Store(val storeId: String, val productCode: String?) : MarketLink
    data class Cart(val id: String) : MarketLink
}

/** Enlaces que llegan a la app (WhatsApp, navegador…); el Market los atiende al abrirse. */
object MarketLinkInbox {
    var pending by mutableStateOf<MarketLink?>(null)
}

@Serializable
data class SharedCartItem(
    val code: String,
    val quantity: Int,
    val excluded: List<String>? = null,
    val addonOf: String? = null,
)

@Serializable
data class SharedCartPayload(
    val id: String,
    val storeId: String,
    val storeName: String? = null,
    val items: List<SharedCartItem> = emptyList(),
    val senderName: String? = null,
    val note: String? = null,
)

object SharedCartApi {
    /** Crea el enlace corto del pedido; devuelve su id. */
    suspend fun create(storeId: String, lines: List<CartLine>, sender: String, note: String): String {
        val body = buildJsonObject {
            put("p_store_id", storeId)
            putJsonArray("p_items") {
                lines.forEach { line ->
                    add(buildJsonObject {
                        put("code", line.code)
                        put("quantity", line.quantity)
                        line.excluded?.takeIf { it.isNotEmpty() }?.let { list -> put("excluded", JsonArray(list.map { JsonPrimitive(it) })) }
                        line.addonOf?.let { put("addonOf", it) }
                    })
                }
            }
            put("p_sender_name", sender.trim().ifEmpty { null })
            put("p_note", note.trim().ifEmpty { null })
        }
        return Supabase.rpc(String.serializer(), "market_create_shared_cart", body)
    }

    /** El pedido compartido, o null si venció o no existe. */
    suspend fun get(id: String): SharedCartPayload? {
        val body = JsonObject(mapOf("p_id" to JsonPrimitive(id)))
        return Supabase.rpc(kotlinx.serialization.serializer<SharedCartPayload?>(), "market_get_shared_cart", body)
    }
}


// ---------- Hoja de compartir ----------

/**
 * "Compartir" del Market, igual para un producto y para un pedido: vista
 * previa, mensaje editable y tres salidas — WhatsApp, la hoja del sistema y
 * copiar el enlace.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareOptionsSheet(
    text: MarketText,
    title: String,
    subtitle: String,
    url: String?,
    baseMessage: String,
    error: String? = null,
    onDismiss: () -> Unit,
    preview: @Composable ColumnScope.() -> Unit,
    fields: @Composable ColumnScope.() -> Unit = {},
) {
    val context = LocalContext.current
    var message by remember { mutableStateOf(baseMessage) }
    var edited by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(baseMessage) { if (!edited) message = baseMessage }
    LaunchedEffect(copied) {
        if (copied) {
            delay(2000)
            copied = false
        }
    }
    val fullText = if (url != null) "${message.trim()}\n\n$url" else message.trim()
    val ready = url != null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Paper,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(subtitle, fontSize = 14.sp, color = InkMuted)
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    content = preview,
                )
                fields()
                Text(text.pick("Mensaje", "Message"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it; edited = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                    colors = shareFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Link, null, tint = InkMuted, modifier = Modifier.size(16.dp))
                    Text(
                        url ?: error ?: text.pick("Preparando el enlace…", "Preparing the link…"),
                        fontSize = 13.sp,
                        color = if (url == null && error != null) Color(0xFFB91C1C) else InkMuted,
                        maxLines = 1,
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).navigationBarsPadding().alpha(if (ready) 1f else 0.5f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { ShareLinks.openWhatsapp(context, fullText) },
                    enabled = ready,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color(0xFF0B3D1F)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                ) { Text("WhatsApp", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { ShareLinks.openChooser(context, title, fullText) },
                        enabled = ready,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    ) {
                        Icon(Icons.Rounded.Share, null, tint = Ink, modifier = Modifier.size(18.dp))
                        Text("  " + text.pick("Más opciones", "More options"), color = Ink, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Ventas365", url))
                            copied = true
                        },
                        enabled = ready,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (copied) BrandGreen else Color.Black.copy(alpha = 0.12f)),
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    ) {
                        Icon(if (copied) Icons.Rounded.Check else Icons.Rounded.Link, null, tint = Ink, modifier = Modifier.size(18.dp))
                        Text(
                            "  " + if (copied) text.pick("Copiado", "Copied") else text.pick("Copiar enlace", "Copy link"),
                            color = Ink,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun shareFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedBorderColor = BrandGreen,
    unfocusedBorderColor = Color.Black.copy(alpha = 0.1f),
)

// ---------- Compartir producto ----------

@Composable
fun ShareProductSheet(product: MarketProduct, store: MarketStore, text: MarketText, onDismiss: () -> Unit) {
    val price = Money.format(product.unitPrice, store.currencyCode)
    val name = product.description.titleCase()
    ShareOptionsSheet(
        text = text,
        title = text.pick("Compartir producto", "Share product"),
        subtitle = text.pick(
            "Quien lo abra llega directo a este producto y lo puede pedir.",
            "Whoever opens it goes straight to this product and can order it.",
        ),
        url = ShareLinks.product(store.storeId, product.code),
        baseMessage = text.pick("Mira esto en ${store.displayName} 👀\n*$name* · $price", "Check this out at ${store.displayName} 👀\n*$name* · $price"),
        onDismiss = onDismiss,
        preview = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RemoteImage(product.imageUrl, Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 2)
                    Text(store.displayName, fontSize = 13.sp, color = InkMuted)
                    Text(price, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
            }
        },
    )
}

// ---------- Compartir pedido ----------

@Composable
fun ShareCartSheet(storeCart: StoreCart, defaultSender: String?, text: MarketText, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("ventas365_market", Context.MODE_PRIVATE) }
    var sender by remember {
        mutableStateOf(prefs.getString("share_sender_name", null) ?: defaultSender?.trim()?.substringBefore(' ').orEmpty())
    }
    var note by remember { mutableStateOf("") }
    var url by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val quickNotes = listOf(
        text.pick("¿Me lo pides, porfa? 🙏", "Could you order it for me? 🙏"),
        text.pick("Para la casa 🏠", "For the house 🏠"),
        text.pick("Cuando puedas 🙂", "Whenever you can 🙂"),
    )

    // Lo que va en el enlace: si cambia, se prepara uno nuevo (con una pausa
    // para no crear uno por cada letra).
    val signature = storeCart.lines.joinToString(";") { "${it.id}x${it.quantity}" } + "|$sender|$note"
    LaunchedEffect(signature) {
        url = null
        error = null
        delay(600)
        runCatching { SharedCartApi.create(storeCart.storeId, storeCart.lines, sender, note) }
            .onSuccess {
                url = ShareLinks.cart(it)
                if (sender.isNotBlank()) prefs.edit().putString("share_sender_name", sender.trim()).apply()
            }
            .onFailure { error = text.pick("No se pudo preparar el enlace. Revisa tu conexión.", "Couldn't prepare the link. Check your connection.") }
    }

    val total = Money.format(storeCart.total, storeCart.currency)
    val lines = storeCart.lines.joinToString("\n") { line ->
        "• ${line.quantity}x ${line.description.titleCase()}" + (line.exclusionNote?.let { " (${text.pick("Sin", "Without")}: $it)" } ?: "")
    }
    val name = sender.trim()
    val intro = when {
        note.isNotBlank() -> note.trim()
        name.isNotEmpty() -> text.pick("$name te comparte este pedido", "$name is sharing this order with you")
        else -> text.pick("Te comparto este pedido", "Here's an order for you")
    }
    val message = text.pick(
        "$intro\n\n🛒 *${storeCart.storeName}* · $total\n$lines\n\nÁbrelo, revísalo y haz el pedido aquí 👇",
        "$intro\n\n🛒 *${storeCart.storeName}* · $total\n$lines\n\nOpen it, review it and place the order here 👇",
    )

    ShareOptionsSheet(
        text = text,
        title = text.pick("Compartir pedido", "Share order"),
        subtitle = text.pick(
            "Envíalo a quien hará el pedido: lo abre con todo listo y lo pide con un toque.",
            "Send it to whoever will place the order: they open it ready to go and order with one tap.",
        ),
        url = url,
        baseMessage = message,
        error = error,
        onDismiss = onDismiss,
        preview = {
            Text(storeCart.storeName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(
                "${storeCart.itemCount} ${text.pick("productos", "products")} · $total",
                fontSize = 13.sp,
                color = InkMuted,
            )
            Row(Modifier.padding(top = 6.dp)) {
                storeCart.lines.take(5).forEachIndexed { index, line ->
                    RemoteImage(
                        line.imageUrl,
                        Modifier.offset(x = (-8 * index).dp).size(40.dp).clip(RoundedCornerShape(10.dp))
                            .border(2.dp, Color.White, RoundedCornerShape(10.dp)),
                    )
                }
            }
        },
        fields = {
            Text(text.pick("Tu nombre", "Your name"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
            OutlinedTextField(
                value = sender,
                onValueChange = { sender = it.take(60) },
                placeholder = { Text(text.pick("Para que sepan de quién es", "So they know who it is from")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = shareFieldColors(),
                shape = RoundedCornerShape(12.dp),
            )
            Text(text.pick("Nota para quien hará el pedido", "Note for whoever places the order"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(280) },
                placeholder = { Text(text.pick("Ej.: que llegue antes de las 7", "E.g.: deliver before 7")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = shareFieldColors(),
                shape = RoundedCornerShape(12.dp),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                quickNotes.forEach { quick ->
                    val active = note == quick
                    Text(
                        quick,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) BrandGreenDeep else Ink,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) BrandGreenTint else Color.White)
                            .border(1.dp, if (active) BrandGreen else Color.Black.copy(alpha = 0.1f), CircleShape)
                            .clickable { note = if (active) "" else quick }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        },
    )
}

// ---------- Pedido compartido recibido ----------

/** Renglón del pedido compartido cruzado con el catálogo de hoy. */
data class ResolvedSharedLine(val item: SharedCartItem, val product: MarketProduct?) {
    /** Lo que se puede pedir hoy (limitado por el stock). */
    val quantity: Int
        get() {
            val product = product ?: return 0
            val stock = product.stock ?: return item.quantity
            return maxOf(0, minOf(item.quantity, stock))
        }
}

data class SharedCartPresentation(val shared: SharedCartPayload, val store: MarketStore, val products: List<MarketProduct>)

/**
 * Lo que ve quien abre un pedido compartido: quién lo manda, su nota, los
 * productos con el precio de hoy y el total. Nada entra al carrito hasta que
 * la persona lo decide; si ya tenía un pedido en la tienda, elige si sumarlo
 * o reemplazarlo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedCartReceiveSheet(presentation: SharedCartPresentation, state: MarketState, onDismiss: () -> Unit) {
    val text = state.text
    val shared = presentation.shared
    val store = presentation.store
    val lines = shared.items.map { item -> ResolvedSharedLine(item, presentation.products.firstOrNull { it.code == item.code }) }
    val available = lines.filter { it.quantity > 0 }
    val total = available.sumOf { (it.product?.unitPrice ?: 0.0) * it.quantity }
    val currentCount = state.cart.carts.firstOrNull { it.storeId == store.storeId }?.itemCount ?: 0
    val sender = shared.senderName?.trim().orEmpty()
    var replace by remember { mutableStateOf(false) }

    fun apply(checkout: Boolean) {
        if (replace) state.cart.clear(store.storeId)
        available.forEach { line ->
            line.product?.let { state.cart.add(it, store, line.quantity, line.item.excluded.orEmpty(), line.item.addonOf) }
        }
        onDismiss()
        state.tab = HubTab.CART
        state.stacks.getValue(HubTab.CART).clear()
        if (checkout) state.push(MarketRoute.Order(store.storeId))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Paper,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    "🛒 " + text.pick("Pedido compartido", "Shared order"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandGreenDeep,
                    modifier = Modifier.clip(CircleShape).background(BrandGreenTint).padding(horizontal = 10.dp, vertical = 4.dp),
                )
                Text(
                    if (sender.isEmpty()) text.pick("Te compartieron un pedido", "Someone shared an order with you")
                    else text.pick("$sender te compartió un pedido", "$sender shared an order with you"),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                Text(
                    text.pick(
                        "En ${store.displayName}. Revísalo, cámbialo si quieres y haz el pedido.",
                        "At ${store.displayName}. Review it, change it if you like and place the order.",
                    ),
                    fontSize = 14.sp,
                    color = InkMuted,
                )
                shared.note?.takeIf { it.isNotBlank() }?.let { note ->
                    Text(
                        "“$note”" + if (sender.isNotEmpty()) " — $sender" else "",
                        fontSize = 15.sp,
                        color = Ink,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.04f)).padding(12.dp),
                    )
                }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    lines.forEach { line -> SharedLineRow(line, store, text) }
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${text.total} · ${available.sumOf { it.quantity }} ${text.pick("productos", "products")}",
                            color = InkMuted,
                            modifier = Modifier.weight(1f),
                        )
                        Text(Money.format(total, store.currencyCode), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                    }
                }
                Text(text.pick("Los precios son los de hoy en la tienda.", "Prices are the store's current prices."), fontSize = 12.sp, color = InkMuted)
                if (currentCount > 0 && available.isNotEmpty()) {
                    Text(
                        text.pick(
                            "Ya tienes $currentCount producto(s) en tu pedido de esta tienda",
                            "You already have $currentCount product(s) in your order at this store",
                        ),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkMuted,
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf(false to text.pick("Sumarlo a mi pedido", "Add it to my order"), true to text.pick("Reemplazar mi pedido", "Replace my order"))
                            .forEachIndexed { index, (value, label) ->
                                SegmentedButton(
                                    selected = replace == value,
                                    onClick = { replace = value },
                                    shape = SegmentedButtonDefaults.itemShape(index, 2),
                                ) { Text(label, fontSize = 13.sp) }
                            }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (available.isEmpty()) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    ) { Text(text.pick("Ver la tienda", "See the store"), fontWeight = FontWeight.Bold) }
                } else {
                    OutlinedButton(onClick = { apply(false) }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).heightIn(min = 50.dp)) {
                        Text(text.pick("Agregar y revisar", "Add and review"), color = Ink, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { apply(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    ) { Text(text.pick("Hacer el pedido", "Place the order"), fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun SharedLineRow(line: ResolvedSharedLine, store: MarketStore, text: MarketText) {
    val unavailable = line.quantity == 0
    Row(
        Modifier.fillMaxWidth().alpha(if (unavailable) 0.55f else 1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RemoteImage(line.product?.imageUrl, Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(line.product?.description?.titleCase() ?: text.pick("Producto", "Product"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 2)
            line.item.excluded?.takeIf { it.isNotEmpty() }?.let {
                Text("${text.pick("Sin", "Without")}: ${it.joinToString(", ")}", fontSize = 12.sp, color = InkMuted)
            }
            line.item.addonOf?.let { Text(text.pick("Adicional de $it", "Add-on for $it"), fontSize = 12.sp, color = InkMuted) }
            val warn = Color(0xFFA1410B)
            if (unavailable) {
                Text(text.pick("Ya no está disponible", "No longer available"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = warn)
            } else if (line.quantity < line.item.quantity) {
                Text(
                    text.pick("Solo quedan ${line.quantity} (pidieron ${line.item.quantity})", "Only ${line.quantity} left (${line.item.quantity} requested)"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = warn,
                )
            }
        }
        val product = line.product
        if (product != null && !unavailable) {
            Column(horizontalAlignment = Alignment.End) {
                Text("${line.quantity}×", fontSize = 12.sp, color = InkMuted)
                Text(Money.format(product.unitPrice * line.quantity, store.currencyCode), fontSize = 14.sp, color = Ink)
            }
        }
    }
}

// ---------- Enlaces que llegan a la app ----------

/**
 * Abre en el Market lo que llegó por un enlace: la ficha del producto o el
 * pedido compartido.
 */
@Composable
fun MarketLinkHandler(state: MarketState) {
    val text = state.text
    var shared by remember { mutableStateOf<SharedCartPresentation?>(null) }
    var missing by remember { mutableStateOf(false) }
    val pending = MarketLinkInbox.pending

    LaunchedEffect(pending) {
        val link = pending ?: return@LaunchedEffect
        MarketLinkInbox.pending = null
        when (link) {
            is MarketLink.Store -> {
                val store = runCatching { MarketApi.store(link.storeId) }.getOrNull()
                if (store == null) {
                    missing = true
                    return@LaunchedEffect
                }
                val code = link.productCode
                if (code == null) {
                    state.tab = HubTab.HOME
                    state.push(MarketRoute.Store(store))
                    return@LaunchedEffect
                }
                val product = runCatching { MarketApi.products(store.storeId) }.getOrNull()?.firstOrNull { it.code == code }
                state.tab = HubTab.HOME
                state.push(MarketRoute.Store(store))
                if (product != null) state.openDetail(product, store) else missing = true
            }
            is MarketLink.Cart -> {
                val payload = runCatching { SharedCartApi.get(link.id) }.getOrNull()
                val store = payload?.let { runCatching { MarketApi.store(it.storeId) }.getOrNull() }
                if (payload == null || store == null) {
                    missing = true
                    return@LaunchedEffect
                }
                val products = runCatching { MarketApi.products(store.storeId) }.getOrNull().orEmpty()
                shared = SharedCartPresentation(payload, store, products)
            }
        }
    }

    shared?.let { SharedCartReceiveSheet(it, state) { shared = null } }
    if (missing) {
        AlertDialog(
            onDismissRequest = { missing = false },
            confirmButton = { TextButton(onClick = { missing = false }) { Text("OK") } },
            title = { Text(text.pick("Este enlace ya no está disponible", "This link is no longer available")) },
            text = { Text(text.pick("Pídele a quien te lo envió que lo comparta de nuevo.", "Ask whoever sent it to share it again.")) },
        )
    }
}

/** Botón redondo de compartir (ficha de producto). */
@Composable
fun ShareIconButton(label: String, onClick: () -> Unit) {
    androidx.compose.material3.IconButton(onClick = onClick) {
        Icon(Icons.Rounded.Share, label, tint = Ink)
    }
}
