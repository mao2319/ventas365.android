package app.ventas365

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.viewinterop.AndroidView
import app.ventas365.ui.theme.BrandBlue
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import app.ventas365.ui.theme.Paper

/**
 * El sitio (Negocios) con barra propia, como WebScreen de iOS: menú ☰,
 * título y, en la landing, Entrar a mi tienda y Crear tienda; abajo Market,
 * Negocios y Domicilios, WhatsApp y "…", y la Ayuda flotante.
 */
@Composable
fun WebSectionScreen(
    web: StoreWebView,
    section: Section,
    language: AppLanguage,
    onNavigate: (Section?) -> Unit,
) {
    val es = language == AppLanguage.ES
    val context = LocalContext.current
    LaunchedEffect(section, language) { web.open(section, language) }
    // Atrás retrocede dentro del sitio; en su primera página vuelve al inicio de la app.
    BackHandler { if (!web.goBack()) onNavigate(null) }
    val accent = BrandBlue
    val landing = section == Section.NEGOCIOS && web.isPublicPage && !web.failed

    Column(Modifier.fillMaxSize().background(Color.White).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Box(Modifier.fillMaxWidth().background(Paper)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                AppMenuButton(language, section, accent, onNavigate) { close ->
                    if (landing) {
                        HorizontalDivider()
                        var languages by remember { mutableStateOf(false) }
                        MenuItem(Icons.Outlined.Language, if (es) "Idioma" else "Language", false) { languages = true }
                        DropdownMenu(expanded = languages, onDismissRequest = { languages = false }) {
                            AppLanguage.entries.forEach { option ->
                                MenuItem(Icons.Outlined.Language, option.label, option == language) {
                                    languages = false
                                    close()
                                    web.switchLanguage(option, section)
                                }
                            }
                        }
                        MenuItem(Icons.Outlined.LocalOffer, if (es) "Planes y Precios" else "Plans and pricing", false) { close(); web.sendLandingAction("go", "precios") }
                        MenuItem(Icons.Outlined.QuestionAnswer, if (es) "Preguntas frecuentes" else "FAQ", false) { close(); web.sendLandingAction("go", "faq") }
                        HorizontalDivider()
                        MenuItem(Icons.AutoMirrored.Outlined.Send, if (es) "Crear mi Tienda Gratis" else "Create my free store", false) { close(); web.sendLandingAction("createStore") }
                        MenuItem(Icons.Outlined.Storefront, if (es) "Entrar a mi tienda" else "Sign in to my store", false) { close(); web.sendLandingAction("storeLogin") }
                    }
                }
                Text(
                    if (es) "Negocios" else "Business",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                if (landing) {
                    // Entrar a mi tienda y crear tienda (antes, íconos del encabezado web).
                    Box(
                        Modifier.size(44.dp).shadow(4.dp, CircleShape).clip(CircleShape).background(Color.White)
                            .clickable { web.sendLandingAction("storeLogin") },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Outlined.Storefront, if (es) "Entrar a mi tienda" else "Sign in to my store", tint = accent) }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(44.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(accent)
                            .clickable { web.sendLandingAction("createStore") },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.AutoMirrored.Rounded.Send, if (es) "Crear mi tienda gratis" else "Create my free store", tint = Color.White) }
                } else {
                    // Mismo ancho que el ☰, para centrar el título.
                    Spacer(Modifier.width(44.dp))
                }
            }
            if (web.progress in 1..99 && !web.failed) {
                LinearProgressIndicator(
                    progress = { web.progress / 100f },
                    modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.BottomCenter),
                    color = accent,
                    trackColor = Color.Transparent,
                )
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = {
                    // La vista es la misma al volver a entrar: se saca de donde estaba.
                    (web.view.parent as? ViewGroup)?.removeView(web.view)
                    web.view
                },
            )
            if (web.failed) OfflineScreen(strings = language.strings, onRetry = web::reload, onHome = { onNavigate(null) })
            if (!web.failed) {
                SupportFloatingButton(
                    language,
                    accent,
                    Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp),
                )
            }
        }
        if (landing) {
            NativeFooterBar(section, language, onSection = { onNavigate(it) }, onOpenPath = { web.openPath(it, language) }, onWhatsapp = {
                context.openUrl(SupportLinks.whatsapp(language))
            })
        }
    }
}

/**
 * Pie nativo de las páginas públicas (reemplaza el pie web, que se oculta):
 * Market, Negocios y Domicilios como pestañas y, aparte, WhatsApp y "…".
 */
@Composable
fun NativeFooterBar(
    current: Section?,
    language: AppLanguage,
    onSection: (Section) -> Unit,
    onOpenPath: (String) -> Unit,
    onWhatsapp: () -> Unit,
) {
    val es = language == AppLanguage.ES
    val context = LocalContext.current
    var more by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.weight(1f).shadow(6.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(Color.White).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            FooterTab(Icons.Outlined.ShoppingBag, "Market", current == Section.MARKET, Modifier.weight(1f)) { onSection(Section.MARKET) }
            FooterTab(if (current == Section.NEGOCIOS) Icons.Rounded.Work else Icons.Outlined.Work, if (es) "Negocios" else "Business", current == Section.NEGOCIOS, Modifier.weight(1f)) {
                onSection(Section.NEGOCIOS)
            }
            FooterTab(Icons.Outlined.TwoWheeler, if (es) "Domicilios" else "Deliveries", current == Section.DOMICILIOS, Modifier.weight(1f)) { onSection(Section.DOMICILIOS) }
        }
        Row(
            Modifier.shadow(6.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(46.dp, 56.dp).clickable(onClick = onWhatsapp), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.Chat, if (es) "Hablar con soporte por WhatsApp" else "Chat with support on WhatsApp", tint = Ink)
            }
            Box {
                Box(Modifier.size(46.dp, 56.dp).clickable { more = true }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MoreHoriz, if (es) "Más opciones" else "More options", tint = Ink)
                }
                DropdownMenu(expanded = more, onDismissRequest = { more = false }, containerColor = Color.White) {
                    MenuItem(Icons.Outlined.CameraAlt, "@soy_ventas365", false) { more = false; context.openUrl(SupportLinks.INSTAGRAM) }
                    MenuItem(Icons.Outlined.Info, if (es) "Qué es Ventas365" else "What is Ventas365", false) { more = false; onOpenPath(SupportLinks.ABOUT_PATH) }
                    MenuItem(Icons.Outlined.Lock, if (es) "Política de privacidad" else "Privacy policy", false) { more = false; onOpenPath(SupportLinks.PRIVACY_PATH) }
                }
            }
        }
    }
}

@Composable
private fun FooterTab(icon: ImageVector, title: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(50))
            .background(if (selected) Ink.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(enabled = !selected, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (selected) Ink else InkMuted, modifier = Modifier.size(20.dp))
        Text(title, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, color = if (selected) Ink else InkMuted, maxLines = 1)
    }
}
