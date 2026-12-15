package app.ventas365.market

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ventas365.ui.theme.BrandGreen
import app.ventas365.ui.theme.BrandGreenTint
import app.ventas365.ui.theme.BrandOrange
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import app.ventas365.ui.theme.Paper
import kotlinx.coroutines.launch

/**
 * Catálogo de una tienda: portada, datos de entrega, calificación, buscador
 * propio, barra de categorías y productos (como MarketStoreScreen de iOS).
 */
@Composable
fun MarketStoreScreen(store: MarketStore, state: MarketState) {
    val text = state.text
    var products by remember(store.storeId) { mutableStateOf<List<MarketProduct>?>(null) }
    var catalog by remember(store.storeId) { mutableStateOf<List<MarketProduct>>(emptyList()) }
    var failed by remember(store.storeId) { mutableStateOf(false) }
    var rating by remember(store.storeId) { mutableStateOf<MarketRating?>(null) }
    var query by rememberSaveable(store.storeId) { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    suspend fun load() {
        failed = false
        runCatching { MarketApi.products(store.storeId) }
            .onSuccess { all ->
                catalog = all
                // Los "solo como adicional" no se muestran sueltos (van en la ficha del plato).
                products = all.filter { it.addonOnly != true }
            }
            .onFailure { failed = true }
        rating = runCatching { MarketApi.ratingSummary(store.storeId) }.getOrNull()
    }
    LaunchedEffect(store.storeId) { load() }

    val customizable = state.customizableCodes(store.storeId)
    val isOpen = state.openStates[store.storeId]
    val storeCart = state.cart.carts.firstOrNull { it.storeId == store.storeId }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            InnerTopBar(store.displayName, state) {
                val favorite = state.favorites.isFavorite(store.storeId)
                IconButton(onClick = { state.favorites.toggle(store.storeId) }) {
                    Icon(
                        if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        null,
                        tint = if (favorite) SaleRed else Ink,
                    )
                }
            }
            val items = products
            val term = fold(query)
            // Categorías del catálogo; los adicionales del comercio van al final.
            val addons = catalog.filter { it.addonOnly == true || it.offerAsAddon == true }
            val groups = items.orEmpty().groupBy { it.categoryName }
            val names = groups.keys
                .filter { name -> !(fold(name).startsWith("adicional") && groups[name].orEmpty().all { it.offerAsAddon == true }) }
                .sortedWith(compareBy<String> { it.isEmpty() }.thenBy(String.CASE_INSENSITIVE_ORDER) { it })
            val sections = names.map { (it.ifEmpty { text.others }) to groups[it].orEmpty() } +
                (if (addons.isEmpty()) emptyList() else listOf(text.addons to addons))

            LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
                item { StoreHeader(store, isOpen, rating, text) }
                item { SearchField(query, text.searchProducts) { query = it } }
                when {
                    failed -> item { CenteredMessage(text.productsError, action = text.retry) { scope.launch { load() } } }
                    items == null -> item {
                        Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BrandOrange) }
                    }
                    items.isEmpty() -> item { CenteredMessage(text.productsSoon, text.noProducts) }
                    term.isNotEmpty() -> {
                        val found = items.filter { fold(it.description).contains(term) || fold(it.brand.orEmpty()).contains(term) }
                        if (found.isEmpty()) {
                            item { Text(text.noMatches, color = InkMuted, modifier = Modifier.fillMaxWidth().padding(top = 40.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                        } else {
                            item {
                                ProductGrid(found, store, state, customizable)
                            }
                        }
                    }
                    else -> {
                        if (sections.size > 1) {
                            item {
                                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(sections.size) { index ->
                                        CategoryChip(sections[index].first) {
                                            // Encabezado + buscador van antes: cada sección ocupa un renglón.
                                            scope.launch { listState.animateScrollToItem(3 + index) }
                                        }
                                    }
                                }
                            }
                        } else {
                            item { Spacer(Modifier.height(1.dp)) }
                        }
                        sections.forEach { (name, sectionProducts) ->
                            item(key = "section-$name") {
                                Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(horizontal = 16.dp))
                                    ProductRail(
                                        products = sectionProducts,
                                        store = store,
                                        cart = state.cart,
                                        text = text,
                                        customizable = customizable,
                                        isFavorite = { state.favorites.isFavorite(it.code, store.storeId) },
                                        onFavorite = { state.favorites.toggle(it.code, store.storeId) },
                                    ) { state.openDetail(it, store) }
                                }
                            }
                        }
                    }
                }
            }
        }
        // Barra "Ver carrito" mientras haya productos de esta tienda.
        if (storeCart != null) {
            Button(
                onClick = { state.tab = HubTab.CART },
                colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).heightIn(min = 52.dp),
            ) {
                Text("${text.viewCart} · ${storeCart.itemCount}", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(Money.format(storeCart.total, store.currencyCode), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ProductGrid(items: List<MarketProduct>, store: MarketStore, state: MarketState, customizable: Set<String>) {
    // Cuadrícula de dos columnas dentro de la lista (altura según filas).
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { product ->
                    ProductCard(
                        product = product,
                        store = store,
                        cart = state.cart,
                        text = state.text,
                        customizable = product.code in customizable,
                        favorite = state.favorites.isFavorite(product.code, store.storeId),
                        onFavorite = { state.favorites.toggle(product.code, store.storeId) },
                        modifier = Modifier.weight(1f),
                    ) { state.openDetail(product, store) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoreHeader(store: MarketStore, isOpen: Boolean?, rating: MarketRating?, text: MarketText) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RemoteImage(store.coverUrl, Modifier.fillMaxWidth().height(140.dp), Icons.Outlined.Storefront)
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            RemoteImage(store.logoUrl, Modifier.size(60.dp).clip(CircleShape).border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape), Icons.Outlined.Storefront)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(store.displayName, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                if (store.place.isNotEmpty()) Text(store.place, fontSize = 14.sp, color = InkMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isOpen != null) OpenBadge(isOpen, text)
                    if (rating != null && rating.count > 0) {
                        Text(text.rating(rating.average, rating.count), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
                    }
                }
            }
        }
        val facts = buildList {
            val low = store.deliveryTimeMin
            val high = store.deliveryTimeMax
            if (low != null && high != null) add("$low–$high ${text.minutes}")
            store.deliveryCost?.let { add(if (it == 0.0) text.freeDelivery else "${text.delivery} ${Money.format(it, store.currencyCode)}") }
            store.minimumOrder?.takeIf { it > 0 }?.let { add("${text.minimum} ${Money.format(it, store.currencyCode)}") }
        }
        if (facts.isNotEmpty()) {
            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                facts.forEach { fact ->
                    Text(
                        fact,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Ink,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

/** Un adicional ofrecido con un plato (el producto y cuántos se pueden pedir). */
private data class AddonOption(val product: MarketProduct, val max: Int)

/**
 * Detalle de un producto en una hoja inferior: foto, precio, ingredientes (se
 * tocan para quitarlos), adicionales y una barra para agregar y seguir al pedido.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductDetailSheet(product: MarketProduct, store: MarketStore, state: MarketState, onDismiss: () -> Unit) {
    val text = state.text
    val cart = state.cart
    val haptics = LocalHapticFeedback.current
    var ingredients by remember(product.id) { mutableStateOf<List<MarketApi.Ingredient>>(emptyList()) }
    val excluded = remember(product.id) { mutableStateOf<List<String>>(emptyList()) }
    var addonOptions by remember(product.id) { mutableStateOf<List<AddonOption>>(emptyList()) }
    val addonQuantities = remember(product.id) { mutableStateMapOf<String, Int>() }
    var quantity by remember(product.id) { mutableIntStateOf(1) }
    var justAdded by remember(product.id) { mutableStateOf(false) }
    var sharing by remember(product.id) { mutableStateOf(false) }
    if (sharing) ShareProductSheet(product, store, text) { sharing = false }

    LaunchedEffect(product.id) {
        ingredients = MarketApi.ingredients(store.storeId, product.code)
        // Adicionales: primero los sugeridos para este plato; luego todos los de la tienda.
        val links = MarketApi.addons(store.storeId, product.code)
        val isAddon = product.offerAsAddon == true || product.addonOnly == true
        if (!(links.isEmpty() && isAddon)) {
            val all = runCatching { MarketApi.products(store.storeId) }.getOrNull() ?: return@LaunchedEffect
            val seen = mutableSetOf(product.code)
            val options = mutableListOf<AddonOption>()
            links.forEach { link ->
                all.firstOrNull { it.code == link.addonCode }?.takeIf { seen.add(it.code) }?.let { options += AddonOption(it, link.maxQuantity) }
            }
            all.filter { (it.offerAsAddon == true || it.addonOnly == true) && seen.add(it.code) }.forEach { options += AddonOption(it, 5) }
            addonOptions = options
        }
    }

    val room = product.stock?.let { maxOf(0, it - cart.quantity(store.storeId, product.code)) }
    val soldOut = room == 0
    val amount = room?.let { minOf(quantity, maxOf(1, it)) } ?: quantity
    val addonsTotal = addonOptions.sumOf { it.product.unitPrice * (addonQuantities[it.product.code] ?: 0) }
    val storeCart = cart.carts.firstOrNull { it.storeId == store.storeId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Paper,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                HeartButton(state.favorites.isFavorite(product.code, store.storeId), 40.dp) { state.favorites.toggle(product.code, store.storeId) }
                // Compartir el producto: WhatsApp, la hoja del sistema o el enlace.
                ShareIconButton(text.pick("Compartir", "Share")) { sharing = true }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, text.close, tint = Ink) }
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RemoteImage(product.imageUrl, Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(16.dp)))
                product.brand?.takeIf { it.isNotBlank() }?.let { Text(it.titleCase(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkMuted) }
                Text(product.description, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(Money.format(product.unitPrice, store.currencyCode), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
                    product.compareAtPrice?.takeIf { it > product.unitPrice }?.let {
                        Text(Money.format(it, store.currencyCode), color = InkMuted, textDecoration = TextDecoration.LineThrough)
                    }
                    product.discountPercent?.let { Text("-$it%", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SaleRed) }
                }
                product.stock?.let { Text("$it ${text.inStock}", fontSize = 14.sp, color = InkMuted) }
                Text(store.displayName, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = InkMuted)

                if (ingredients.isNotEmpty()) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(text.ingredients, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text(text.ingredientsHint, fontSize = 13.sp, color = InkMuted)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ingredients.forEach { ingredient ->
                                val removed = ingredient.name in excluded.value
                                val label = if (ingredient.amount.isEmpty() || removed) ingredient.name else "${ingredient.name} · ${ingredient.amount}"
                                Row(
                                    Modifier.clip(RoundedCornerShape(50))
                                        .background(if (removed) SaleRed.copy(alpha = 0.08f) else BrandGreenTint)
                                        .border(1.dp, if (removed) SaleRed.copy(alpha = 0.35f) else Color.Transparent, RoundedCornerShape(50))
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            excluded.value = if (removed) excluded.value - ingredient.name else excluded.value + ingredient.name
                                            justAdded = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(if (removed) Icons.Rounded.Close else Icons.Rounded.Check, null, tint = if (removed) SaleRed else Ink, modifier = Modifier.size(12.dp))
                                    Text(
                                        label,
                                        fontSize = 14.sp,
                                        color = if (removed) SaleRed else Ink,
                                        textDecoration = if (removed) TextDecoration.LineThrough else null,
                                    )
                                }
                            }
                        }
                        if (excluded.value.isNotEmpty()) {
                            Text("${text.without}: ${excluded.value.joinToString(", ")}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = SaleRed)
                        }
                    }
                }

                if (addonOptions.isNotEmpty()) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(text.addons, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        addonOptions.forEach { option ->
                            val count = addonQuantities[option.product.code] ?: 0
                            Row(
                                Modifier.fillMaxWidth()
                                    .border(1.dp, if (count > 0) BrandGreen else Color.Black.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (!option.product.imageUrl.isNullOrBlank() && !option.product.imageUrl.startsWith("data:")) {
                                    RemoteImage(option.product.imageUrl, Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(option.product.description.titleCase(), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Ink)
                                    Text("+ ${Money.format(option.product.unitPrice, store.currencyCode)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BrandGreen)
                                }
                                IconButton(onClick = { addonQuantities[option.product.code] = maxOf(0, count - 1); justAdded = false }, enabled = count > 0) {
                                    Icon(Icons.Rounded.Remove, null)
                                }
                                Text("$count", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.widthIn(min = 20.dp))
                                IconButton(onClick = { addonQuantities[option.product.code] = minOf(option.max, count + 1); justAdded = false }, enabled = count < option.max) {
                                    Icon(Icons.Rounded.Add, null)
                                }
                            }
                        }
                    }
                }
            }

            // Barra fija: cantidad, agregar y seguir al pedido.
            Column(
                Modifier.fillMaxWidth().background(Paper).padding(horizontal = 20.dp, vertical = 12.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (justAdded) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = BrandGreen, modifier = Modifier.size(18.dp))
                        Text(text.added, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = BrandGreen)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(Color.White).border(1.dp, Color.Black.copy(alpha = 0.1f), RoundedCornerShape(50)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { quantity = maxOf(1, amount - 1) }, enabled = amount > 1) { Icon(Icons.Rounded.Remove, null) }
                        Text("$amount", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.widthIn(min = 26.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        IconButton(onClick = { quantity = minOf(amount + 1, room ?: Int.MAX_VALUE) }, enabled = room?.let { amount < it } ?: true) {
                            Icon(Icons.Rounded.Add, null)
                        }
                    }
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            cart.add(product, store, amount, excluded.value)
                            // Cada adicional entra como su propio renglón del pedido.
                            addonOptions.forEach { option ->
                                val count = addonQuantities[option.product.code] ?: 0
                                if (count > 0) cart.add(option.product, store, count, emptyList(), addonOf = product.description.titleCase())
                            }
                            addonQuantities.clear()
                            quantity = 1
                            excluded.value = emptyList()
                            justAdded = true
                        },
                        enabled = !soldOut,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text(if (soldOut) text.soldOut else text.add, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (!soldOut) Text(Money.format(product.unitPrice * amount + addonsTotal, store.currencyCode), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (storeCart != null) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 46.dp).clip(RoundedCornerShape(14.dp)).background(BrandGreenTint)
                            .clickable {
                                onDismiss()
                                state.tab = HubTab.CART
                            }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${text.continueToOrder} · ${storeCart.itemCount}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = BrandGreen, modifier = Modifier.weight(1f))
                        Text(Money.format(storeCart.total, store.currencyCode), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = BrandGreen)
                    }
                }
            }
        }
    }
}

/** "Sin: cebolla" y "Adicional de …" bajo un renglón del carrito o del pedido. */
@Composable
fun ExclusionNote(line: CartLine, text: MarketText) {
    line.exclusionNote?.let { Text("${text.without}: $it", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = SaleRed, maxLines = 2) }
    line.addonOf?.let { Text("${text.addonOf} $it", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = BrandGreen, maxLines = 1) }
}

/** Pestaña Carrito: un bloque por tienda con sus renglones, total y "Continuar pedido". */
@Composable
fun CartScreen(state: MarketState) {
    val text = state.text
    val cart = state.cart
    var sharing by remember { mutableStateOf<StoreCart?>(null) }
    sharing?.let { storeCart ->
        ShareCartSheet(storeCart, state.session.customer?.fullName, text) { sharing = null }
    }
    if (cart.carts.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Outlined.ShoppingCart, null, tint = InkMuted, modifier = Modifier.size(40.dp))
            Text(text.cartEmptyTitle, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(top = 8.dp))
            Text(text.cartEmptyBody, fontSize = 14.sp, color = InkMuted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text(text.cart, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink) }
        items(cart.carts, key = { it.storeId }) { storeCart ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(storeCart.storeName, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                storeCart.lines.forEach { line ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RemoteImage(line.imageUrl, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(line.description, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Ink, maxLines = 2)
                            ExclusionNote(line, text)
                            Text(Money.format(line.subtotal, storeCart.currency), fontSize = 14.sp, color = InkMuted)
                        }
                        QuantityStepper(line.quantity) { cart.setQuantity(it, storeCart.storeId, line.id) }
                    }
                }
                Row {
                    Text(text.total, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.weight(1f))
                    Text(Money.format(storeCart.total, storeCart.currency), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
                Button(
                    onClick = { state.push(MarketRoute.Order(storeCart.storeId)) },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("${text.continueOrder} · ${storeCart.itemCount}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                // Que otra persona lo revise y lo pida (enlace /c/<id>).
                OutlinedButton(
                    onClick = { sharing = storeCart },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                ) {
                    Icon(Icons.Rounded.Share, null, tint = Ink, modifier = Modifier.size(18.dp))
                    Text("  " + text.pick("Compartir pedido", "Share order"), color = Ink, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = { cart.clear(storeCart.storeId) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Delete, null, tint = SaleRed, modifier = Modifier.size(18.dp))
                    Text(" ${text.emptyCart}", color = SaleRed)
                }
            }
        }
    }
}
