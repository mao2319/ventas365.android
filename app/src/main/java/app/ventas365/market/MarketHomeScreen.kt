package app.ventas365.market

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ventas365.ui.theme.BrandOrange
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import app.ventas365.ui.theme.Paper
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Datos del Inicio del Market; los comparten "Ver todos" y las categorías. */
class MarketHomeModel {
    enum class Status { LOADING, LOADED, FAILED }

    var status by mutableStateOf(Status.LOADING)
    var stores by mutableStateOf<List<MarketStore>>(emptyList())
    var categories by mutableStateOf<List<MarketCategory>>(emptyList())
    var trending by mutableStateOf<List<MostSearchedProduct>>(emptyList())
    var discounts by mutableStateOf<List<MostSearchedProduct>>(emptyList())

    suspend fun load(openStates: MutableMap<String, Boolean>, force: Boolean = false) {
        if (status == Status.LOADED && !force) return
        status = Status.LOADING
        stores = runCatching { MarketApi.stores() }.getOrElse {
            status = Status.FAILED
            return
        }
        status = Status.LOADED
        val ids = stores.map { it.storeId }
        coroutineScope {
            val loadedCategories = async { runCatching { MarketApi.categories(ids) }.getOrNull() }
            val loadedStates = async { runCatching { MarketApi.openStates() }.getOrNull() }
            val loadedTrending = async { runCatching { MarketApi.mostSearched(60) }.getOrNull() }
            val loadedDiscounts = async { runCatching { MarketApi.discounted(stores, 60) }.getOrNull() }
            categories = loadedCategories.await().orEmpty()
            loadedStates.await()?.let { openStates.clear(); openStates.putAll(it) }
            trending = loadedTrending.await().orEmpty()
            discounts = loadedDiscounts.await().orEmpty()
        }
    }

    fun storeById(id: String) = stores.firstOrNull { it.storeId == id }
}

/** Inicio del Market nativo: categorías, comercios, descuentos y lo más buscado. */
@Composable
fun MarketHomeScreen(state: MarketState, onExit: () -> Unit) {
    val model = state.home
    val text = state.text
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { model.load(state.openStates) }

    when (model.status) {
        MarketHomeModel.Status.LOADING -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BrandOrange)
        }
        MarketHomeModel.Status.FAILED -> CenteredMessage(text.errorTitle, text.errorBody, text.retry) {
            scope.launch { model.load(state.openStates, force = true) }
        }
        MarketHomeModel.Status.LOADED -> PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    model.load(state.openStates, force = true)
                    refreshing = false
                }
            },
        ) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Vuelve al inicio de la app (Market, Negocios, Domicilios).
                        IconButton(onClick = onExit) { Icon(Icons.Rounded.Home, text.appHome, tint = Ink) }
                        Text(text.title, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Ink)
                    }
                }
                if (model.categories.isNotEmpty()) {
                    item { SectionTitle(text.categories, action = text.seeAllFeminine) { state.push(MarketRoute.AllCategories) } }
                    item {
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(model.categories.take(14), key = { it.id }) { category ->
                                CategoryTile(category) { state.push(MarketRoute.Category(category)) }
                            }
                        }
                    }
                }
                item { SectionTitle(text.stores, action = text.seeAll) { state.push(MarketRoute.AllStores) } }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(model.stores, key = { it.storeId }) { store ->
                            Box {
                                StoreCard(store, state.openStates[store.storeId], text) { state.push(MarketRoute.Store(store)) }
                                Box(Modifier.padding(8.dp)) {
                                    HeartButton(state.favorites.isFavorite(store.storeId)) { state.favorites.toggle(store.storeId) }
                                }
                            }
                        }
                    }
                }
                if (model.discounts.isNotEmpty()) {
                    item { SectionTitle(text.onSale) }
                    item { TrendingRail(model.discounts, state) }
                }
                if (model.trending.isNotEmpty()) {
                    item { SectionTitle(text.trending) }
                    item { TrendingRail(model.trending, state) }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

/** Fila de productos de varias tiendas (descuentos, más buscados): cada tarjeta dice de qué tienda es. */
@Composable
private fun TrendingRail(items: List<MostSearchedProduct>, state: MarketState) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(items, key = { it.id }) { item ->
            val store = state.home.storeById(item.storeId) ?: return@items
            val product = item.asProduct
            Column(Modifier.width(158.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ProductCard(
                    product = product,
                    store = store,
                    cart = state.cart,
                    text = state.text,
                    customizable = false,
                    favorite = state.favorites.isFavorite(product.code, store.storeId),
                    onFavorite = { state.favorites.toggle(product.code, store.storeId) },
                ) { state.openDetail(product, store) }
                Text(store.displayName, fontSize = 12.sp, color = InkMuted, maxLines = 1, modifier = Modifier.padding(horizontal = 4.dp))
            }
        }
    }
}

/** Barra superior de las pantallas internas: atrás y título. */
@Composable
fun InnerTopBar(title: String, state: MarketState, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().background(Paper).padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { state.pop() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, state.text.back, tint = Ink) }
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 1, modifier = Modifier.weight(1f))
        actions()
    }
}

@Composable
fun SearchField(value: String, placeholder: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = BrandOrange,
            unfocusedBorderColor = Color.Black.copy(alpha = 0.08f),
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

/** "Ver todos" los comercios, con buscador. */
@Composable
fun StoresListScreen(state: MarketState) {
    val text = state.text
    var query by rememberSaveable { mutableStateOf("") }
    val term = fold(query)
    val shown = state.home.stores.filter { term.isEmpty() || fold(it.name).contains(term) || fold(it.place).contains(term) }
    Column(Modifier.fillMaxSize()) {
        InnerTopBar(text.stores, state)
        SearchField(query, text.searchStores) { query = it }
        if (shown.isEmpty()) {
            CenteredMessage(text.empty)
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(shown, key = { it.storeId }) { store ->
                    StoreRow(
                        store,
                        state.openStates[store.storeId],
                        text,
                        state.favorites.isFavorite(store.storeId),
                        { state.favorites.toggle(store.storeId) },
                    ) { state.push(MarketRoute.Store(store)) }
                    HorizontalDivider(Modifier.padding(start = 82.dp), color = Color.Black.copy(alpha = 0.06f))
                }
            }
        }
    }
}

/** "Ver todas" las categorías en cuadrícula. */
@Composable
fun CategoriesGridScreen(state: MarketState) {
    val text = state.text
    Column(Modifier.fillMaxSize()) {
        InnerTopBar(text.categories, state)
        if (state.home.categories.isEmpty()) {
            CenteredMessage(text.noCategories)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(96.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(state.home.categories, key = { it.id }) { category ->
                    Box(contentAlignment = Alignment.TopCenter) { CategoryTile(category) { state.push(MarketRoute.Category(category)) } }
                }
            }
        }
    }
}

/** Productos de una categoría en todas las tiendas, una fila por tienda. */
@Composable
fun CategoryResultsScreen(category: MarketCategory, state: MarketState) {
    val text = state.text
    var products by remember(category.name) { mutableStateOf<List<MarketProduct>?>(null) }
    var failed by remember(category.name) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val stores = state.home.stores
    suspend fun load() {
        failed = false
        products = runCatching { MarketApi.products(stores.map { it.storeId }, category.name) }.getOrElse {
            failed = true
            null
        }
    }
    LaunchedEffect(category.name) { load() }

    Column(Modifier.fillMaxSize()) {
        InnerTopBar(category.displayName, state)
        val list = products
        when {
            failed -> CenteredMessage(text.productsError, action = text.retry) { scope.launch { load() } }
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BrandOrange) }
            list.isEmpty() -> CenteredMessage(text.productsSoon, text.noProducts)
            else -> {
                val byStore = list.groupBy { it.storeId.orEmpty() }
                val ordered = stores.filter { it.storeId in byStore }
                LazyColumn(contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                    items(ordered, key = { it.storeId }) { store ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                Modifier.fillMaxWidth().clickable { state.push(MarketRoute.Store(store)) }.padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                RemoteImage(store.logoUrl, Modifier.size(28.dp).clip(CircleShape), Icons.Outlined.Storefront)
                                Text(store.displayName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Icon(Icons.Rounded.ChevronRight, null, tint = InkMuted, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.weight(1f))
                                state.openStates[store.storeId]?.let { OpenBadge(it, text) }
                            }
                            ProductRail(
                                products = byStore[store.storeId].orEmpty(),
                                store = store,
                                cart = state.cart,
                                text = text,
                                customizable = state.customizableCodes(store.storeId),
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
