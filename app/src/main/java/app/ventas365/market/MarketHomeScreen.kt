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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
    var topFavorites by mutableStateOf<List<MostSearchedProduct>>(emptyList())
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
            val loadedFavorites = async { runCatching { MarketApi.topFavorites(60) }.getOrNull() }
            categories = loadedCategories.await().orEmpty()
            loadedStates.await()?.let { openStates.clear(); openStates.putAll(it) }
            trending = loadedTrending.await().orEmpty()
            discounts = loadedDiscounts.await().orEmpty()
            topFavorites = loadedFavorites.await().orEmpty()
        }
    }

    fun storeById(id: String) = stores.firstOrNull { it.storeId == id }
}

/** Inicio del Market nativo: categorías, comercios, descuentos y lo más buscado. */
@Composable
fun MarketHomeScreen(state: MarketState) {
    val model = state.home
    val text = state.text
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    var showCountries by remember { mutableStateOf(false) }
    var showCities by remember { mutableStateOf(false) }
    val place = state.place
    // Pide la ubicación una vez para detectar país y ciudad (si la niega, sigue igual).
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) scope.launch { place.detect() } }
    LaunchedEffect(Unit) {
        model.load(state.openStates)
        if (place.hasLocationPermission()) place.detect() else permission.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    val visibleStores = state.visibleStores()
    val visibleIds = visibleStores.map { it.storeId }.toSet()
    val cityLabel = place.city ?: text.allCities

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
                        Text(text.title, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink)
                        // "Market 🇨🇴 Colombia ⌄": el país del usuario; al tocarlo, se cambia.
                        Row(
                            Modifier.padding(start = 10.dp).clip(RoundedCornerShape(10.dp)).clickable { showCountries = true },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${place.flag} ${place.countryName}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1)
                            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = BrandOrange)
                        }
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
                // "Comercios en Bogotá ⌄": la ciudad del usuario, con las demás para cambiar.
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text.stores, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Row(
                            Modifier.weight(1f).padding(start = 6.dp).clip(RoundedCornerShape(8.dp)).clickable { showCities = true },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text.inCity(cityLabel), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1)
                            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = BrandOrange)
                        }
                        Text(
                            text.seeAll,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandOrange,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { state.push(MarketRoute.AllStores) }.padding(6.dp),
                        )
                    }
                }
                if (visibleStores.isEmpty()) {
                    item {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Text(text.pick("Todavía no hay comercios en $cityLabel.", "There are no stores in $cityLabel yet."), fontSize = 15.sp, color = InkMuted)
                            if (place.city != null) {
                                Text(
                                    text.pick("Ver todas las ciudades", "See all cities"),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrandOrange,
                                    modifier = Modifier.clickable { place.chooseCity(null) }.padding(vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(visibleStores, key = { it.storeId }) { store ->
                            Box {
                                StoreCard(store, state.openStates[store.storeId], text) { state.push(MarketRoute.Store(store)) }
                                Box(Modifier.padding(8.dp)) {
                                    HeartButton(state.favorites.isFavorite(store.storeId)) { state.favorites.toggle(store.storeId) }
                                }
                            }
                        }
                    }
                }
                // Descuentos y lo más buscado de la ciudad elegida.
                val discounts = model.discounts.filter { it.storeId in visibleIds }
                if (discounts.isNotEmpty()) {
                    item { SectionTitle("${text.onSale} ${text.inCity(cityLabel)}") }
                    item { TrendingRail(discounts, state) }
                }
                val trending = model.trending.filter { it.storeId in visibleIds }
                if (trending.isNotEmpty()) {
                    item { SectionTitle("${text.trending} ${text.inCity(cityLabel)}") }
                    item { TrendingRail(trending, state) }
                }
                val favorites = model.topFavorites.filter { it.storeId in visibleIds }
                if (favorites.isNotEmpty()) {
                    item { SectionTitle("${text.pick("Productos favoritos", "Favorite products")} ${text.inCity(cityLabel)}") }
                    item { TrendingRail(favorites, state) }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
    if (showCountries) {
        CountryDialog(text.pick("Tu país", "Your country"), onClose = { showCountries = false }) { place.chooseCountry(it.iso2) }
    }
    if (showCities) {
        CityDialog(state) { showCities = false }
    }
}

/** Ciudades con comercios en el país, más la detectada y "Todas las ciudades". */
@Composable
private fun CityDialog(state: MarketState, onClose: () -> Unit) {
    val text = state.text
    val place = state.place
    val cities = state.countryStores().mapNotNull { it.city?.trim()?.takeIf(String::isNotEmpty) }
        .distinctBy { normalizedCity(it) }
        .sorted()
    val detected = place.detectedCity?.takeIf { found -> cities.none { normalizedCity(it) == normalizedCity(found) } }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onClose,
        title = { Text(text.pick("Ciudad", "City")) },
        text = {
            LazyColumn {
                item {
                    Choice(text.pick("Todas las ciudades", "All cities"), place.city == null) { place.chooseCity(null); onClose() }
                }
                if (detected != null) {
                    item { Choice("$detected · ${text.pick("tu ubicación", "your location")}", false) { place.chooseCity(detected); onClose() } }
                }
                items(cities) { name ->
                    Choice(name, normalizedCity(place.city) == normalizedCity(name)) { place.chooseCity(name); onClose() }
                }
            }
        },
        confirmButton = {},
    )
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
    val shown = state.visibleStores().filter { term.isEmpty() || fold(it.name).contains(term) || fold(it.place).contains(term) }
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
    val stores = state.visibleStores()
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
