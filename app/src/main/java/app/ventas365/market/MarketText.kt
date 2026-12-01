package app.ventas365.market

import app.ventas365.AppLanguage

/** Textos del Market nativo (la app trae español e inglés), como MarketText de iOS. */
class MarketText(val language: AppLanguage) {
    fun pick(es: String, en: String) = if (language == AppLanguage.ES) es else en

    val title = "Market"
    val stores get() = pick("Comercios", "Stores")
    val categories get() = pick("Categorías", "Categories")
    val seeAll get() = pick("Ver todos", "See all")
    val seeAllFeminine get() = pick("Ver todas", "See all")
    val searchStores get() = pick("Busca tiendas", "Search stores")
    val searchProducts get() = pick("Busca en esta tienda", "Search this store")
    val empty get() = pick("No encontramos tiendas con esa búsqueda.", "No stores match your search.")
    val noCategories get() = pick("Todavía no hay categorías disponibles.", "No categories available yet.")
    val errorTitle get() = pick("No pudimos cargar las tiendas", "We couldn't load the stores")
    val errorBody get() = pick("Revisa tu conexión e inténtalo de nuevo.", "Check your connection and try again.")
    val retry get() = pick("Reintentar", "Try again")
    val productsError get() = pick("No pudimos cargar los productos.", "We couldn't load the products.")
    val noProducts get() = pick("Esta tienda aún no tiene productos disponibles.", "This store has no products available yet.")
    val productsSoon get() = pick("Pronto habrá productos aquí", "Products coming soon")
    val noMatches get() = pick("No hay productos con esa búsqueda.", "No products match your search.")
    val delivery get() = pick("Domicilio", "Delivery")
    val freeDelivery get() = pick("Domicilio gratis", "Free delivery")
    val minimum get() = pick("Pedido mínimo", "Minimum order")
    val minutes = "min"
    val others get() = pick("Otros", "Other")
    val addons get() = pick("Adicionales", "Add-ons")
    val open get() = pick("Abierto", "Open")
    val closed get() = pick("Cerrado", "Closed")
    val viewCart get() = pick("Ver carrito", "View cart")
    val close get() = pick("Cerrar", "Close")
    val back get() = pick("Atrás", "Back")
    val inStock get() = pick("disponibles", "in stock")
    val onSale get() = pick("En descuento", "On sale")
    val trending get() = pick("Los más buscados", "Most searched")
    val add get() = pick("Agregar", "Add")
    val soldOut get() = pick("Agotado", "Sold out")
    val added get() = pick("Agregado a tu pedido", "Added to your order")
    val continueToOrder get() = pick("Continuar con el pedido", "Continue to order")
    val ingredients get() = pick("Ingredientes", "Ingredients")
    val ingredientsHint get() = pick("Toca un ingrediente para quitarlo de tu pedido.", "Tap an ingredient to leave it out.")
    val without get() = pick("Sin", "No")
    val addonOf get() = pick("Adicional de", "Add-on for")
    val customizable get() = pick("Personalizable", "Customizable")

    // Pestañas y carrito
    val home get() = pick("Inicio", "Home")
    val search get() = pick("Buscar", "Search")
    val favorites get() = pick("Favoritos", "Favorites")
    val cart get() = pick("Carrito", "Cart")
    val account get() = pick("Cuenta", "Account")
    val cartEmptyTitle get() = pick("Tu carrito está vacío", "Your cart is empty")
    val cartEmptyBody get() = pick("Agrega productos desde el catálogo de una tienda.", "Add products from a store's catalog.")
    val total get() = pick("Total", "Total")
    val continueOrder get() = pick("Continuar pedido", "Continue order")
    val emptyCart get() = pick("Vaciar carrito", "Empty cart")
    val appHome get() = pick("Inicio de Ventas365", "Ventas365 home")

    fun rating(average: Double, count: Int) = "★ %.1f (%d)".format(average, count)
    fun swipeToSee(count: Int) = pick("Desliza para ver los $count", "Swipe to see all $count")
    fun inCity(city: String) = pick("en $city", "in $city")
    val allCities get() = pick("todas las ciudades", "all cities")
}
