package app.ventas365.market

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ventas365.AppMenuButton
import app.ventas365.Section
import app.ventas365.ui.theme.BrandOrange
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import app.ventas365.ui.theme.Paper
import kotlinx.coroutines.launch

/**
 * Barra fija arriba del Market (Inicio, Buscar, Favoritos y Carrito), como
 * HomeTopBar de iOS: el menú ☰ y, a su derecha, la dirección predeterminada
 * y el saludo con el nombre del cliente (o "Inicia sesión").
 */
@Composable
fun MarketTopBar(state: MarketState, onNavigate: (Section?) -> Unit) {
    val text = state.text
    val session = state.session
    val customer = session.customer
    var addresses by remember { mutableStateOf<List<SavedAddress>>(emptyList()) }
    var showPicker by remember { mutableStateOf(false) }
    LaunchedEffect(customer?.id) {
        addresses = session.token?.takeIf { customer != null }?.let { OrdersApi.addresses(it) }.orEmpty()
    }
    Row(
        Modifier.fillMaxWidth().background(Paper).padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppMenuButton(state.language, Section.MARKET, BrandOrange, onNavigate)
        if (customer != null) {
            val saved = addresses.firstOrNull { it.isDefault } ?: addresses.firstOrNull()
            val line = when {
                saved != null -> listOf(saved.label, saved.address).filter { it.isNotBlank() }.joinToString(" · ")
                !customer.address.isNullOrBlank() -> customer.address
                else -> text.pick("Agrega tu dirección", "Add your address")
            }
            Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { showPicker = true }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.LocationOn, null, tint = BrandOrange, modifier = Modifier.size(16.dp))
                    Text(line, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = InkMuted, modifier = Modifier.size(16.dp))
                }
                val first = customer.fullName.trim().split(" ").firstOrNull().orEmpty()
                Text(text.pick("Hola, $first", "Hi, $first"), fontSize = 13.sp, color = InkMuted, maxLines = 1, modifier = Modifier.padding(start = 20.dp))
            }
        } else {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { state.tab = HubTab.ACCOUNT }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.AccountCircle, null, tint = BrandOrange, modifier = Modifier.size(16.dp))
                    Text(text.pick("Inicia sesión", "Sign in"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                }
                Text(text.pick("para ver tu dirección", "to see your address"), fontSize = 13.sp, color = InkMuted, modifier = Modifier.padding(start = 20.dp))
            }
        }
    }
    if (showPicker && customer != null) {
        AddressPickerDialog(state, addresses, onClose = { showPicker = false }) { addresses = it }
    }
}

/** Elegir la dirección predeterminada (se propone al pedir a domicilio). */
@Composable
private fun AddressPickerDialog(state: MarketState, addresses: List<SavedAddress>, onClose: () -> Unit, onChanged: (List<SavedAddress>) -> Unit) {
    val text = state.text
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(text.pick("Tus direcciones", "Your addresses")) },
        text = {
            if (addresses.isEmpty()) {
                Text(
                    text.pick(
                        "Aún no tienes direcciones guardadas. Se guardan al hacer un pedido a domicilio.",
                        "You don't have saved addresses yet. They're saved when you place a delivery order.",
                    ),
                )
            } else {
                LazyColumn {
                    items(addresses, key = { it.id }) { saved ->
                        Choice(listOf(saved.label, saved.address, saved.city).filter { it.isNotBlank() }.joinToString(" · "), saved.isDefault) {
                            if (saved.isDefault || working) return@Choice
                            val token = state.session.token ?: return@Choice
                            working = true
                            scope.launch {
                                OrdersApi.saveAddress(token, saved.id, saved.label, saved.address, saved.city, saved.department, true)
                                onChanged(OrdersApi.addresses(token))
                                working = false
                                onClose()
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(text.close) } },
    )
}
