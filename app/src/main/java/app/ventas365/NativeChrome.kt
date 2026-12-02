package app.ventas365

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import app.ventas365.ui.theme.Paper

/** Soporte por WhatsApp e enlaces del sitio (como SupportLinks de iOS). */
object SupportLinks {
    private const val WHATSAPP_NUMBER = "573016226348"
    const val INSTAGRAM = "https://www.instagram.com/soy_ventas365"
    const val ABOUT_PATH = "/que-es-ventas365"
    const val PRIVACY_PATH = "/privacidad"

    fun whatsapp(language: AppLanguage): String {
        val text = if (language == AppLanguage.ES) "Hola necesito ayuda con el sistema de ventas365" else "Hi, I need help with the Ventas365 system"
        return "https://wa.me/$WHATSAPP_NUMBER?text=${Uri.encode(text)}"
    }

    fun site(path: String, language: AppLanguage) = "${BuildConfig.BASE_URL}${language.urlPrefix}$path?idioma=${language.code}"
}

fun Context.openUrl(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

val WhatsappGreen = Color(0xFF128C4A)

/**
 * Menú ☰ de Market, Negocios y Domicilios (como AppMenuButton de iOS):
 * siempre Inicio, Market, Negocios, Domicilios y Ayuda (la sección actual va
 * marcada); `extra` agrega opciones propias de la pantalla.
 * `onNavigate(null)` vuelve al inicio de la app.
 */
@Composable
fun AppMenuButton(
    language: AppLanguage,
    current: Section?,
    tint: Color,
    onNavigate: (Section?) -> Unit,
    extra: @Composable ColumnScope.(close: () -> Unit) -> Unit = {},
) {
    var open by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    val es = language == AppLanguage.ES
    Box {
        Box(
            Modifier.size(44.dp).shadow(4.dp, CircleShape).clip(CircleShape).background(Color.White)
                .border(1.dp, Color.Black.copy(alpha = 0.06f), CircleShape)
                .clickable { open = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Menu, if (es) "Menú" else "Menu", tint = tint)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Color.White) {
            val close = { open = false }
            MenuItem(Icons.Outlined.Home, if (es) "Inicio" else "Home", false) { close(); onNavigate(null) }
            MenuItem(Icons.Outlined.ShoppingBag, "Market", current == Section.MARKET) { close(); if (current != Section.MARKET) onNavigate(Section.MARKET) }
            MenuItem(Icons.Outlined.Work, if (es) "Negocios" else "Business", current == Section.NEGOCIOS) { close(); if (current != Section.NEGOCIOS) onNavigate(Section.NEGOCIOS) }
            MenuItem(Icons.Outlined.TwoWheeler, if (es) "Domicilios" else "Deliveries", current == Section.DOMICILIOS) {
                close(); if (current != Section.DOMICILIOS) onNavigate(Section.DOMICILIOS)
            }
            MenuItem(Icons.AutoMirrored.Outlined.HelpOutline, if (es) "Ayuda" else "Help", false) { close(); showHelp = true }
            extra(close)
        }
    }
    if (showHelp) SupportSheet(language, tint) { showHelp = false }
}

@Composable
fun MenuItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
        leadingIcon = { Icon(if (selected) Icons.Rounded.Check else icon, null, tint = Ink) },
        onClick = onClick,
    )
}

/** Ayuda: WhatsApp de soporte, Instagram, Qué es Ventas365 y privacidad (como SupportScreen de iOS). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportSheet(language: AppLanguage, tint: Color, onClose: () -> Unit) {
    val context = LocalContext.current
    val es = language == AppLanguage.ES
    ModalBottomSheet(onDismissRequest = onClose, containerColor = Paper) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (es) "Ayuda" else "Help", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)
                    .clickable { context.openUrl(SupportLinks.whatsapp(language)) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(WhatsappGreen), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, null, tint = Color.White)
                }
                Column {
                    Text(if (es) "Escríbenos por WhatsApp" else "Message us on WhatsApp", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Text(if (es) "Te respondemos lo antes posible." else "We'll reply as soon as we can.", fontSize = 13.sp, color = InkMuted)
                }
            }
            Text(
                if (es) "Pedidos, pagos, domicilios o tu cuenta: cuéntanos qué pasó." else "Orders, payments, deliveries or your account: tell us what happened.",
                fontSize = 13.sp,
                color = InkMuted,
            )
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)) {
                SheetRow(Icons.Outlined.CameraAlt, "@soy_ventas365", tint) { context.openUrl(SupportLinks.INSTAGRAM) }
                HorizontalDivider(color = Color.Black.copy(alpha = 0.06f))
                SheetRow(Icons.Outlined.Info, if (es) "Qué es Ventas365" else "What is Ventas365", tint) { context.openUrl(SupportLinks.site(SupportLinks.ABOUT_PATH, language)) }
                HorizontalDivider(color = Color.Black.copy(alpha = 0.06f))
                SheetRow(Icons.Outlined.Lock, if (es) "Política de privacidad" else "Privacy policy", tint) { context.openUrl(SupportLinks.site(SupportLinks.PRIVACY_PATH, language)) }
            }
            Box(Modifier.padding(bottom = 16.dp))
        }
    }
}

@Composable
private fun SheetRow(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, null, tint = tint)
        Text(label, fontSize = 15.sp, color = Ink)
    }
}

/** Botón flotante de Ayuda (encima de las pestañas del Market y de Domicilios). */
@Composable
fun SupportFloatingButton(language: AppLanguage, tint: Color, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(
        modifier.size(48.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(Color.White).clickable { open = true },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Message, if (language == AppLanguage.ES) "Ayuda y soporte" else "Help and support", tint = tint)
    }
    if (open) SupportSheet(language, tint) { open = false }
}
