package app.ventas365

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

/** Inicio de la app: las formas de usar Ventas365 (comprar, vender, repartir). */
@Composable
fun HomeScreen(language: AppLanguage, onLanguage: (AppLanguage) -> Unit, onOpen: (Section) -> Unit) {
    val strings = language.strings
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        LanguageToggle(
            current = language,
            label = strings.language,
            onSelect = onLanguage,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 16.dp),
        )
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.logo_ventas365),
                contentDescription = null,
                modifier = Modifier.size(104.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text("Ventas365", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
            Text(
                strings.tagline,
                fontSize = 15.sp,
                color = InkMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(36.dp))
            Text(
                strings.question,
                modifier = Modifier.fillMaxWidth(),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
            )
            Spacer(Modifier.height(12.dp))
            SectionCard(
                title = "Market",
                description = strings.marketDescription,
                openLabel = strings.open,
                icon = R.drawable.ic_market,
                accent = BrandOrange,
                onClick = { onOpen(Section.MARKET) },
            )
            Spacer(Modifier.height(14.dp))
            SectionCard(
                title = strings.businessTitle,
                description = strings.businessDescription,
                openLabel = strings.open,
                icon = R.drawable.ic_negocios,
                accent = BrandViolet,
                onClick = { onOpen(Section.NEGOCIOS) },
            )
            Spacer(Modifier.height(14.dp))
            SectionCard(
                title = strings.couriersTitle,
                description = strings.couriersDescription,
                openLabel = strings.open,
                icon = R.drawable.ic_domicilios,
                accent = BrandGreen,
                onClick = { onOpen(Section.DOMICILIOS) },
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    description: String,
    openLabel: String,
    @DrawableRes icon: Int,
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
        Box(
            modifier = Modifier.size(56.dp).clip(CircleShape).background(accent),
            contentAlignment = Alignment.Center,
        ) {
            Image(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(28.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(description, fontSize = 14.sp, lineHeight = 19.sp, color = InkMuted)
        }
        Image(painter = painterResource(R.drawable.ic_chevron_right), contentDescription = null, modifier = Modifier.size(24.dp))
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
