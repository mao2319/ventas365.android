package app.ventas365.market

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.ventas365.AppLanguage
import app.ventas365.ui.theme.BrandOrange
import app.ventas365.ui.theme.Paper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class HubTab { HOME, SEARCH, FAVORITES, CART, ACCOUNT }

/** Pantallas que se apilan dentro de una pestaña (como NavigationStack de iOS). */
sealed interface MarketRoute {
    data class Store(val store: MarketStore) : MarketRoute
    data class Category(val category: MarketCategory) : MarketRoute
    data object AllStores : MarketRoute
    data object AllCategories : MarketRoute
    data class Order(val storeId: String) : MarketRoute
    data object Login : MarketRoute
    data object Register : MarketRoute
    data object MyOrders : MarketRoute
    data object Addresses : MarketRoute
    data class Purchase(val purchase: CustomerPurchase) : MarketRoute
    data class Claim(val purchase: CustomerPurchase) : MarketRoute
    data object Proofs : MarketRoute
    data object Billing : MarketRoute
}

/**
 * Estado compartido del Market nativo: carrito, favoritos, pestaña activa y
 * las pantallas abiertas de cada pestaña. Lo usan todas las pantallas.
 */
class MarketState(
    val language: AppLanguage,
    val cart: MarketCart,
    val favorites: MarketFavorites,
    val session: MarketSession,
    val place: UserPlace,
    val scope: CoroutineScope,
) {
    val text = MarketText(language)
    val home = MarketHomeModel()
    var tab by mutableStateOf(HubTab.HOME)
    val stacks: Map<HubTab, MutableList<MarketRoute>> = HubTab.entries.associateWith { mutableStateListOf<MarketRoute>() }

    /** Tiendas abiertas ahora (se cargan en el Inicio y las usa la tienda). */
    val openStates = mutableStateMapOf<String, Boolean>()

    /** Productos personalizables por tienda (tienen ingredientes). */
    private val customizable = mutableStateMapOf<String, Set<String>>()

    /** Producto abierto en la hoja de detalle. */
    var detail by mutableStateOf<Pair<MarketProduct, MarketStore>?>(null)

    fun push(route: MarketRoute) {
        stacks.getValue(tab).add(route)
    }

    fun pop(): Boolean {
        val stack = stacks.getValue(tab)
        if (stack.isEmpty()) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    /** Al Inicio del Market, desde la raíz. */
    fun goHome() {
        stacks.getValue(HubTab.HOME).clear()
        tab = HubTab.HOME
    }

    /** Comercios del país del usuario (las tiendas sin país son de Colombia). */
    fun countryStores(): List<MarketStore> = home.stores.filter { (it.countryIso ?: "CO").uppercase() == place.countryIso }

    /** Y, si eligió (o se detectó) una ciudad, solo los de esa ciudad. */
    fun visibleStores(): List<MarketStore> {
        val city = place.city ?: return countryStores()
        return countryStores().filter { normalizedCity(it.city) == normalizedCity(city) }
    }

    fun customizableCodes(storeId: String): Set<String> {
        if (storeId !in customizable) {
            customizable[storeId] = emptySet()
            scope.launch { customizable[storeId] = MarketApi.customizableCodes(storeId) }
        }
        return customizable[storeId].orEmpty()
    }

    fun openDetail(product: MarketProduct, store: MarketStore) {
        detail = product to store
    }
}

/**
 * Market nativo: pestañas Inicio, Buscar, Favoritos, Carrito y Cuenta (como la
 * app iOS). `onExit` vuelve al inicio de la app.
 */
@Composable
fun MarketHub(language: AppLanguage, onLanguage: (AppLanguage) -> Unit, onNavigate: (app.ventas365.Section?) -> Unit) {
    val onExit = { onNavigate(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember(language) {
        MarketState(language, MarketCart(context), MarketFavorites(context.applicationContext, scope), MarketSession(context), UserPlace.get(context), scope)
    }
    val text = state.text

    // Sesión al día y favoritos de la cuenta (o del dispositivo sin sesión).
    LaunchedEffect(Unit) { state.session.refresh() }
    LaunchedEffect(state.session.customer?.id) {
        val token = state.session.token
        if (token != null && state.session.isSignedIn) state.favorites.attach(token) else state.favorites.reload(null)
    }

    // Atrás: cierra la pantalla abierta de la pestaña; en la raíz vuelve al
    // Inicio del Market y, desde ahí, al inicio de la app.
    BackHandler {
        when {
            state.detail != null -> state.detail = null
            state.pop() -> Unit
            state.tab != HubTab.HOME -> state.tab = HubTab.HOME
            else -> onExit()
        }
    }

    Scaffold(
        containerColor = Paper,
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                val colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = BrandOrange,
                    selectedTextColor = BrandOrange,
                    indicatorColor = BrandOrange.copy(alpha = 0.12f),
                )
                listOf(
                    Triple(HubTab.HOME, text.home, Icons.Outlined.Storefront),
                    Triple(HubTab.SEARCH, text.search, Icons.Outlined.Search),
                    Triple(HubTab.FAVORITES, text.favorites, Icons.Outlined.FavoriteBorder),
                    Triple(HubTab.CART, text.cart, Icons.Outlined.ShoppingCart),
                    Triple(HubTab.ACCOUNT, text.account, Icons.Outlined.AccountCircle),
                ).forEach { (tab, label, icon) ->
                    NavigationBarItem(
                        selected = state.tab == tab,
                        onClick = {
                            // Tocar la pestaña activa la vuelve a su raíz.
                            if (state.tab == tab) state.stacks.getValue(tab).clear()
                            state.tab = tab
                        },
                        icon = {
                            if (tab == HubTab.CART && state.cart.itemCount > 0) {
                                BadgedBox(badge = { Badge { Text("${state.cart.itemCount}") } }) { Icon(icon, null) }
                            } else {
                                Icon(icon, null)
                            }
                        },
                        label = { Text(label) },
                        colors = colors,
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().background(Paper).padding(padding)) {
            val route = state.stacks.getValue(state.tab).lastOrNull()
            androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
                // Arriba, fija: el menú ☰ y la dirección con el saludo (como iOS).
                if (route == null && state.tab != HubTab.ACCOUNT) MarketTopBar(state, onNavigate)
                Box(Modifier.weight(1f)) {
                    when {
                        route != null -> RouteScreen(route, state)
                        state.tab == HubTab.HOME -> MarketHomeScreen(state)
                        state.tab == HubTab.CART -> CartScreen(state)
                        state.tab == HubTab.SEARCH -> SearchScreen(state)
                        state.tab == HubTab.FAVORITES -> FavoritesScreen(state)
                        else -> AccountScreen(state, onLanguage)
                    }
                }
            }
            // Ayuda flotante sobre las pestañas (sube si está la barra "Ver carrito").
            val raised = route is MarketRoute.Store && state.cart.carts.any { it.storeId == route.store.storeId }
            app.ventas365.SupportFloatingButton(
                state.language,
                app.ventas365.ui.theme.BrandOrange,
                Modifier.align(androidx.compose.ui.Alignment.BottomEnd).padding(end = 16.dp, bottom = if (raised) 84.dp else 16.dp),
            )
        }
    }

    state.detail?.let { (product, store) ->
        ProductDetailSheet(product, store, state) { state.detail = null }
    }
    // Productos y pedidos compartidos que llegan por enlace.
    MarketLinkHandler(state)
}

@Composable
private fun RouteScreen(route: MarketRoute, state: MarketState) {
    when (route) {
        is MarketRoute.Store -> MarketStoreScreen(route.store, state)
        is MarketRoute.Category -> CategoryResultsScreen(route.category, state)
        MarketRoute.AllStores -> StoresListScreen(state)
        MarketRoute.AllCategories -> CategoriesGridScreen(state)
        is MarketRoute.Order -> OrderScreen(route.storeId, state)
        MarketRoute.Login -> LoginScreen(state)
        MarketRoute.Register -> RegisterScreen(state)
        MarketRoute.MyOrders -> MyOrdersScreen(state)
        MarketRoute.Addresses -> AddressesScreen(state)
        is MarketRoute.Purchase -> PurchaseDetailScreen(route.purchase, state)
        is MarketRoute.Claim -> ClaimScreen(route.purchase, state)
        MarketRoute.Proofs -> PaymentProofsScreen(state)
        MarketRoute.Billing -> BillingScreen(state)
    }
}
