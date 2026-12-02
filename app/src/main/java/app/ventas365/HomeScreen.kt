package app.ventas365

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.ventas365.market.CountryDialog
import app.ventas365.market.UserPlace
import app.ventas365.ui.theme.BrandBlue
import kotlinx.coroutines.launch
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ventas365.ui.theme.BrandGreen
import app.ventas365.ui.theme.BrandOrange
import app.ventas365.ui.theme.BrandViolet
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import app.ventas365.ui.theme.Paper
import app.ventas365.ui.theme.Ventas365Theme

/** Inicio de la app: las formas de usar Ventas365 (comprar, vender, repartir) y Ayuda, como iOS. */
@Composable
fun HomeScreen(language: AppLanguage, onLanguage: (AppLanguage) -> Unit, onOpen: (Section) -> Unit) {
    val strings = language.strings
    val es = language == AppLanguage.ES
    val context = LocalContext.current
    val place = remember { UserPlace.get(context) }
    var showCountry by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Detecta país y ciudad con la ubicación (si la persona la permite).
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scope.launch { place.detect() }
    }
    LaunchedEffect(Unit) {
        if (place.hasLocationPermission()) place.detect() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.logo_ventas365),
                contentDescription = null,
                modifier = Modifier.size(104.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text("Ventas365", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
            Text(strings.tagline, fontSize = 15.sp, color = InkMuted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            // "Tu país: 🇨🇴 Colombia ⌄": detectado (región o ubicación) y se puede cambiar.
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Color.White)
                    .border(1.dp, Ink.copy(alpha = 0.1f), RoundedCornerShape(50))
                    .clickable { showCountry = true }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(if (es) "Tu país:" else "Your country:", fontSize = 15.sp, color = InkMuted)
                Text("${place.flag} ${place.countryName}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = InkMuted, modifier = Modifier.size(16.dp))
            }
            // Ciudad desde donde se conecta (por la ubicación, o la elegida).
            (place.detectedCity ?: place.city)?.let { city ->
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.NearMe, null, tint = InkMuted, modifier = Modifier.size(14.dp))
                    Text(if (es) "Te conectas desde $city" else "You're connecting from $city", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = InkMuted)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(strings.question, modifier = Modifier.fillMaxWidth(), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(12.dp))
            SectionCard("Market", strings.marketDescription, strings.open, R.drawable.fluent_market, BrandOrange) { onOpen(Section.MARKET) }
            Spacer(Modifier.height(14.dp))
            SectionCard(strings.businessTitle, strings.businessDescription, strings.open, R.drawable.fluent_negocios, BrandBlue) { onOpen(Section.NEGOCIOS) }
            Spacer(Modifier.height(14.dp))
            SectionCard(strings.couriersTitle, strings.couriersDescription, strings.open, R.drawable.fluent_domicilios, BrandGreen) { onOpen(Section.DOMICILIOS) }
            Spacer(Modifier.height(14.dp))
            // Ayuda: escribir a soporte por WhatsApp desde el inicio.
            SectionCard(
                if (es) "Ayuda" else "Help",
                if (es) "Escríbenos por WhatsApp y te ayudamos." else "Message us on WhatsApp and we'll help.",
                strings.open,
                R.drawable.fluent_ayuda,
                WhatsappGreen,
            ) { context.openUrl(SupportLinks.whatsapp(language)) }
        }
        LanguageToggle(
            current = language,
            label = strings.language,
            onSelect = onLanguage,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 16.dp),
        )
    }
    if (showCountry) CountryDialog(if (es) "Tu país" else "Your country", onClose = { showCountry = false }) { place.chooseCountry(it.iso2) }
}

@Composable
private fun SectionCard(
    title: String,
    description: String,
    openLabel: String,
    @DrawableRes image: Int,
    accent: Color,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .clickable(role = Role.Button, onClickLabel = "$openLabel $title", onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Ícono 3D de Fluent Emoji (el mismo de la app iOS).
        Box(
            modifier = Modifier.size(56.dp).clip(CircleShape).background(accent.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(painter = painterResource(image), contentDescription = null, modifier = Modifier.size(38.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(description, fontSize = 14.sp, lineHeight = 19.sp, color = InkMuted)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Ink)
    }
}

/** Selector de idioma del inicio: los dos idiomas a la vista, el actual resaltado. */
@Composable
private fun LanguageToggle(
    current: AppLanguage,
    label: String,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(Color.White)
            .border(1.dp, Ink.copy(alpha = 0.14f), shape)
            .padding(3.dp)
            .semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        AppLanguage.entries.forEach { language ->
            val selected = language == current
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(if (selected) Ink else Color.Transparent)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(language) })
                    .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                    .padding(horizontal = 12.dp)
                    .semantics { contentDescription = language.label },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    language.code.uppercase(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else InkMuted,
                )
            }
        }
    }
}

/** Cuando el sitio no carga: en vez de la página de error del navegador. */
@Composable
fun OfflineScreen(strings: AppStrings, onRetry: () -> Unit, onHome: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(Paper).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.logo_ventas365),
            contentDescription = null,
            modifier = Modifier.size(72.dp),
        )
        Spacer(Modifier.height(20.dp))
        Text(strings.offlineTitle, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text(
            strings.offlineBody,
            fontSize = 15.sp,
            color = InkMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = BrandViolet)) {
            Text(strings.retry)
        }
        TextButton(onClick = onHome) { Text(strings.backHome, color = BrandViolet) }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    Ventas365Theme { HomeScreen(language = AppLanguage.ES, onLanguage = {}, onOpen = {}) }
}
