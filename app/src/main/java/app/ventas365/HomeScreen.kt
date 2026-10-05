package app.ventas365

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ventas365.ui.theme.BrandOrange
import app.ventas365.ui.theme.BrandViolet
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import app.ventas365.ui.theme.Paper
import app.ventas365.ui.theme.Ventas365Theme

/** Inicio de la app: las dos formas de usar Ventas365. */
@Composable
fun HomeScreen(onOpen: (Section) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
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
                "Abierto todos los días del año",
                fontSize = 15.sp,
                color = InkMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(36.dp))
            Text(
                "¿Qué quieres hacer hoy?",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
            )
            Spacer(Modifier.height(12.dp))
            SectionCard(
                title = "Market",
                description = "Compra en las tiendas cerca de ti y pide a domicilio o para recoger.",
                icon = R.drawable.ic_market,
                accent = BrandOrange,
                onClick = { onOpen(Section.MARKET) },
            )
            Spacer(Modifier.height(14.dp))
            SectionCard(
                title = "Negocios",
                description = "Administra tu tienda: ventas, inventario, caja y pedidos.",
                icon = R.drawable.ic_negocios,
                accent = BrandViolet,
                onClick = { onOpen(Section.NEGOCIOS) },
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    description: String,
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
            .clickable(role = Role.Button, onClickLabel = "Abrir $title", onClick = onClick)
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

/** Cuando el sitio no carga: en vez de la página de error del navegador. */
@Composable
fun OfflineScreen(onRetry: () -> Unit, onHome: () -> Unit) {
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
        Text("No pudimos conectarnos", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text(
            "Revisa tu conexión a internet e inténtalo de nuevo.",
            fontSize = 15.sp,
            color = InkMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = BrandViolet)) {
            Text("Reintentar")
        }
        TextButton(onClick = onHome) { Text("Volver al inicio", color = BrandViolet) }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    Ventas365Theme { HomeScreen(onOpen = {}) }
}
