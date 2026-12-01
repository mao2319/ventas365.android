package app.ventas365.market

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ventas365.ui.theme.BrandGreen
import app.ventas365.ui.theme.BrandGreenTint
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import app.ventas365.ui.theme.Paper
import coil3.compose.SubcomposeAsyncImage

val SaleRed = Color(0xFFE5332A)

/** Imagen remota con fondo de marca mientras carga o si no hay (como RemoteImage de iOS). */
@Composable
fun RemoteImage(url: String?, modifier: Modifier = Modifier, icon: ImageVector = Icons.Outlined.ShoppingBag, contentScale: ContentScale = ContentScale.Crop) {
    // Los SVG embebidos (data:) no se pueden mostrar como imagen remota.
    if (url.isNullOrBlank() || url.startsWith("data:")) {
        ImagePlaceholder(modifier, icon)
        return
    }
    SubcomposeAsyncImage(
        model = url,
        contentDescription = null,
        contentScale = contentScale,
        modifier = modifier,
        loading = { ImagePlaceholder(Modifier.fillMaxSize(), icon, loading = true) },
        error = { ImagePlaceholder(Modifier.fillMaxSize(), icon) },
    )
}

@Composable
fun ImagePlaceholder(modifier: Modifier = Modifier, icon: ImageVector = Icons.Outlined.ShoppingBag, loading: Boolean = false) {
    BoxWithConstraints(
        modifier = modifier.background(
            Brush.linearGradient(listOf(BrandGreenTint, BrandGreenTint.copy(alpha = 0.45f), Color.White)),
        ),
        contentAlignment = Alignment.Center,
    ) {
        val side = minOf(maxWidth, maxHeight)
        Box(Modifier.size(side * 0.5f).clip(CircleShape).background(Color.White.copy(alpha = 0.7f)))
        Icon(icon, null, tint = BrandGreen.copy(alpha = if (loading) 0.25f else 0.55f), modifier = Modifier.size(maxOf(14.dp, side * 0.22f)))
    }
}

/** Ícono 3D de Fluent Emoji (MIT) por su nombre. */
@Composable
fun FluentIcon(name: String, size: Dp = 20.dp) {
    SubcomposeAsyncImage(model = fluentUrl(name), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(size))
}

@Composable
fun OpenBadge(isOpen: Boolean, text: MarketText) {
    Text(
        if (isOpen) text.open else text.closed,
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (isOpen) BrandGreen else InkMuted).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun HeartButton(isOn: Boolean, size: Dp = 34.dp, onToggle: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.94f))
            .clickable(role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (isOn) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = null,
            tint = if (isOn) SaleRed else Ink,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = app.ventas365.ui.theme.BrandOrange,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(6.dp),
            )
        }
    }
}

@Composable
fun StoreCard(store: MarketStore, isOpen: Boolean?, text: MarketText, onOpen: () -> Unit) {
    Column(
        modifier = Modifier
            .width(240.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .clickable(onClick = onOpen),
    ) {
        Box {
            RemoteImage(store.coverUrl, Modifier.fillMaxWidth().height(110.dp), Icons.Outlined.Storefront)
            if (isOpen != null) Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { OpenBadge(isOpen, text) }
        }
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RemoteImage(
                store.logoUrl,
                Modifier.size(40.dp).clip(CircleShape).border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape),
                Icons.Outlined.Storefront,
            )
            Column {
                Text(store.displayName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Ink)
                if (store.place.isNotEmpty()) Text(store.place, fontSize = 13.sp, color = InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun StoreRow(store: MarketStore, isOpen: Boolean?, text: MarketText, favorite: Boolean, onFavorite: () -> Unit, onOpen: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RemoteImage(store.logoUrl, Modifier.size(52.dp).clip(CircleShape).border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape), Icons.Outlined.Storefront)
        Column(Modifier.weight(1f)) {
            Text(store.displayName, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            if (store.place.isNotEmpty()) Text(store.place, fontSize = 14.sp, color = InkMuted)
        }
        if (isOpen != null) OpenBadge(isOpen, text)
        HeartButton(favorite, 30.dp, onFavorite)
    }
}

@Composable
fun CategoryTile(category: MarketCategory, onOpen: () -> Unit) {
    Column(
        modifier = Modifier.width(80.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(68.dp).clip(CircleShape).background(Color.Gray.copy(alpha = 0.14f)).border(1.dp, Color.Black.copy(alpha = 0.06f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val illustration = category.illustrationUrl
            when {
                illustration != null -> SubcomposeAsyncImage(model = illustration, contentDescription = null, modifier = Modifier.size(44.dp))
                category.imageUrl != null -> RemoteImage(category.imageUrl, Modifier.fillMaxSize().clip(CircleShape))
                else -> Icon(Icons.Outlined.ShoppingBag, null, tint = BrandGreen, modifier = Modifier.size(26.dp))
            }
        }
        Text(category.displayName, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 2, color = Ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** Chip con el ícono 3D de la categoría (si hay regla para su nombre) y el texto. */
@Composable
fun CategoryChip(name: String, selected: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Ink else Color.White)
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MarketCategory(name, 0, null).illustrationUrl?.let { SubcomposeAsyncImage(model = it, contentDescription = null, modifier = Modifier.size(20.dp)) }
        Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (selected) Color.White else Ink)
    }
}

@Composable
fun PriceLabel(product: MarketProduct, currency: String?) {
    // Con descuento: el precio nuevo en rojo y el anterior tachado al lado.
    val discounted = (product.compareAtPrice ?: 0.0) > product.unitPrice
    Row(Modifier.height(22.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(Money.format(product.unitPrice, currency), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (discounted) SaleRed else Ink, maxLines = 1)
        if (discounted) {
            Text(
                Money.format(product.compareAtPrice ?: 0.0, currency),
                fontSize = 12.sp,
                color = InkMuted,
                textDecoration = TextDecoration.LineThrough,
                maxLines = 1,
            )
        }
    }
}

/** Control − cantidad + (verde, como en iOS). */
@Composable
fun QuantityStepper(quantity: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(BrandGreen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = { onChange(quantity - 1) }, modifier = Modifier.size(36.dp)) {
            Icon(if (quantity <= 1) Icons.Outlined.Delete else Icons.Rounded.Remove, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Text("$quantity", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.widthIn(min = 22.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        IconButton(onClick = { onChange(quantity + 1) }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

/** "Agregar" o, si ya está en el carrito, el control de cantidad. */
@Composable
fun CartControl(product: MarketProduct, store: MarketStore, cart: MarketCart) {
    val quantity = cart.quantity(store.storeId, product.code)
    if (quantity == 0) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 36.dp).clip(RoundedCornerShape(50)).background(BrandGreen).clickable { cart.add(product, store) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, null, tint = Color.White)
        }
    } else {
        QuantityStepper(quantity, Modifier.fillMaxWidth()) { next ->
            if (next > quantity) cart.add(product, store) else cart.remove(product, store)
        }
    }
}

@Composable
fun ProductCard(
    product: MarketProduct,
    store: MarketStore,
    cart: MarketCart,
    text: MarketText,
    customizable: Boolean,
    favorite: Boolean,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
) {
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(Color.White)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.clickable(onClick = onOpen), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box {
                    RemoteImage(product.imageUrl, Modifier.fillMaxWidth().height(120.dp))
                    product.discountPercent?.let { discount ->
                        Text(
                            "-$discount%",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(8.dp).clip(RoundedCornerShape(50)).background(SaleRed).padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    // Tiene ingredientes: se pueden quitar al agregarlo o en el carrito.
                    if (customizable) {
                        Row(
                            Modifier.align(Alignment.BottomStart).padding(8.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.94f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Tune, null, tint = BrandGreen, modifier = Modifier.size(12.dp))
                            Text(text.customizable, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = BrandGreen)
                        }
                    }
                }
                Text(
                    product.description,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Ink,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp),
                )
                Box(Modifier.padding(horizontal = 10.dp)) { PriceLabel(product, store.currencyCode) }
            }
            Box(Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp)) { CartControl(product, store, cart) }
        }
        Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { HeartButton(favorite, 30.dp, onFavorite) }
    }
}

/** Productos en una fila que se desliza, con aviso "Desliza para ver los N". */
@Composable
fun ProductRail(
    products: List<MarketProduct>,
    store: MarketStore,
    cart: MarketCart,
    text: MarketText,
    customizable: Set<String>,
    isFavorite: (MarketProduct) -> Boolean,
    onFavorite: (MarketProduct) -> Unit,
    onOpen: (MarketProduct) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(products, key = { it.id }) { product ->
                ProductCard(
                    product = product,
                    store = store,
                    cart = cart,
                    text = text,
                    customizable = product.code in customizable,
                    favorite = isFavorite(product),
                    onFavorite = { onFavorite(product) },
                    modifier = Modifier.width(158.dp),
                ) { onOpen(product) }
            }
        }
        if (products.size > 2) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text.swipeToSee(products.size), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
                Icon(Icons.Rounded.KeyboardDoubleArrowRight, null, tint = InkMuted, modifier = Modifier.size(14.dp))
            }
        }
    }
}

/** Mensaje centrado (vacío, error) con acción opcional. */
@Composable
fun CenteredMessage(title: String, body: String? = null, action: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().background(Paper).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (body != null) Text(body, fontSize = 14.sp, color = InkMuted, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
        if (action != null && onAction != null) {
            androidx.compose.material3.Button(
                onClick = onAction,
                modifier = Modifier.padding(top = 14.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = app.ventas365.ui.theme.BrandOrange),
            ) { Text(action) }
        }
    }
}
