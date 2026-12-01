package app.ventas365.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ventas365.ui.theme.BrandOrange
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import kotlinx.coroutines.delay

/**
 * Buscar en todo el Market: tiendas y productos de todas las tiendas
 * (filtra en el teléfono, como el sitio). Cada búsqueda suma a "Los más buscados".
 */
@Composable
fun SearchScreen(state: MarketState) {
    val text = state.text
    var query by rememberSaveable { mutableStateOf("") }
    var catalog by remember { mutableStateOf<List<MarketProduct>?>(null) }
    LaunchedEffect(Unit) {
        state.home.load(state.openStates)
        catalog = runCatching { MarketApi.allProducts(state.home.stores.map { it.storeId }) }.getOrDefault(emptyList())
    }
    val term = fold(query)
    val stores = if (term.length < 2) emptyList() else state.home.stores.filter { fold(it.name).contains(term) || fold(it.place).contains(term) }
    val products = if (term.length < 2) emptyList() else catalog.orEmpty()
        .filter { it.addonOnly != true && (fold(it.description).contains(term) || fold(it.brand.orEmpty()).contains(term) || fold(it.category.orEmpty()).contains(term)) }
        .take(60)

    // Registra lo encontrado cuando la persona deja de escribir.
    LaunchedEffect(term) {
        if (term.length < 3) return@LaunchedEffect
        delay(1200)
        MarketApi.recordSearchHits(products.take(20), term)
    }

    Column(Modifier.fillMaxSize()) {
        Text(text.search, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(start = 16.dp, top = 12.dp))
        SearchField(query, text.pick("Busca tiendas, productos o categorías", "Search stores, products or categories")) { query = it }
        when {
            catalog == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BrandOrange) }
            term.length < 2 -> {
                if (state.home.trending.isNotEmpty()) {
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitle(text.trending)
                        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp)) {
                            items(state.home.trending.take(20), key = { it.id }) { item ->
                                Text(
                                    item.description,
                                    fontSize = 15.sp,
                                    color = Ink,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                )
                                HorizontalDivider(color = Color.Black.copy(alpha = 0.06f))
                            }
                        }
                    }
                }
            }
            stores.isEmpty() && products.isEmpty() -> CenteredMessage(text.noMatches)
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                if (stores.isNotEmpty()) {
                    item { SectionTitle(text.stores, Modifier.padding(top = 8.dp)) }
                    items(stores, key = { "s-" + it.storeId }) { store ->
                        StoreRow(store, state.openStates[store.storeId], text, state.favorites.isFavorite(store.storeId), { state.favorites.toggle(store.storeId) }) {
                            state.push(MarketRoute.Store(store))
                        }
                    }
                }
                if (products.isNotEmpty()) {
                    item { SectionTitle(text.pick("Productos", "Products"), Modifier.padding(top = 12.dp, bottom = 8.dp)) }
                    val rows = products.chunked(2)
                    items(rows.size) { index ->
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows[index].forEach { product ->
                                val store = state.home.storeById(product.storeId.orEmpty())
                                if (store == null) {
                                    Spacer(Modifier.weight(1f))
                                } else {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        ProductCard(
                                            product = product,
                                            store = store,
                                            cart = state.cart,
                                            text = text,
                                            customizable = false,
                                            favorite = state.favorites.isFavorite(product.code, store.storeId),
                                            onFavorite = { state.favorites.toggle(product.code, store.storeId) },
                                        ) { state.openDetail(product, store) }
                                        Text(store.displayName, fontSize = 12.sp, color = InkMuted, maxLines = 1)
                                    }
                                }
                            }
                            if (rows[index].size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/** Favoritos: tiendas y productos guardados (de la cuenta o del dispositivo). */
@Composable
fun FavoritesScreen(state: MarketState) {
    val text = state.text
    var productsMode by rememberSaveable { mutableStateOf(false) }
    var catalog by remember { mutableStateOf<List<MarketProduct>?>(null) }
    val favoriteStores = state.favorites.stores
    val favoriteProducts = state.favorites.products
    LaunchedEffect(Unit) { state.home.load(state.openStates) }
    // Los productos favoritos se buscan en el catálogo de sus tiendas.
    val productStoreIds = favoriteProducts.map { it.substringBefore('|') }.toSet()
    LaunchedEffect(productStoreIds) {
        catalog = if (productStoreIds.isEmpty()) emptyList() else runCatching { MarketApi.allProducts(productStoreIds.toList()) }.getOrDefault(emptyList())
    }

    Column(Modifier.fillMaxSize()) {
        Text(text.favorites, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(start = 16.dp, top = 12.dp))
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Segment(text.pick("Tiendas", "Stores"), !productsMode, Modifier.weight(1f)) { productsMode = false }
            Segment(text.pick("Productos", "Products"), productsMode, Modifier.weight(1f)) { productsMode = true }
        }
        if (!productsMode) {
            val stores = state.home.stores.filter { it.storeId in favoriteStores }
            if (stores.isEmpty()) {
                CenteredMessage(text.pick("Aún no tienes tiendas favoritas. Toca el corazón en una tienda para guardarla.", "You have no favorite stores yet. Tap the heart on a store to save it."))
            } else {
                LazyColumn {
                    items(stores, key = { it.storeId }) { store ->
                        StoreRow(store, state.openStates[store.storeId], text, true, { state.favorites.toggle(store.storeId) }) { state.push(MarketRoute.Store(store)) }
                    }
                }
            }
        } else {
            val list = catalog
            val products = list.orEmpty().filter { MarketFavorites.key(it.storeId.orEmpty(), it.code) in favoriteProducts }
            when {
                list == null && productStoreIds.isNotEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BrandOrange) }
                products.isEmpty() -> CenteredMessage(text.pick("Aún no tienes productos favoritos. Toca el corazón en un producto para guardarlo.", "You have no favorite products yet. Tap the heart on a product to save it."))
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    val rows = products.chunked(2)
                    items(rows.size) { index ->
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows[index].forEach { product ->
                                val store = state.home.storeById(product.storeId.orEmpty())
                                if (store == null) {
                                    Spacer(Modifier.weight(1f))
                                } else {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        ProductCard(
                                            product = product,
                                            store = store,
                                            cart = state.cart,
                                            text = text,
                                            customizable = false,
                                            favorite = true,
                                            onFavorite = { state.favorites.toggle(product.code, store.storeId) },
                                        ) { state.openDetail(product, store) }
                                        Text(store.displayName, fontSize = 12.sp, color = InkMuted, maxLines = 1)
                                    }
                                }
                            }
                            if (rows[index].size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
