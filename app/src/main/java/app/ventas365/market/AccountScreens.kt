package app.ventas365.market

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ventas365.AppLanguage
import app.ventas365.ui.theme.BrandGreen
import app.ventas365.ui.theme.BrandGreenTint
import app.ventas365.ui.theme.BrandOrange
import app.ventas365.ui.theme.Ink
import app.ventas365.ui.theme.InkMuted
import kotlinx.coroutines.launch

class AuthText(val language: AppLanguage) {
    private fun pick(es: String, en: String) = if (language == AppLanguage.ES) es else en
    val welcomeTitle get() = pick("Tu cuenta del Market", "Your Market account")
    val welcomeBody get() = pick("Entra para pedir, seguir tus pedidos y tener todo a la mano.", "Sign in to order, track your orders and keep everything at hand.")
    val benefitOrders get() = pick("Pide a domicilio o para recoger", "Order for delivery or pickup")
    val benefitTrack get() = pick("Sigue el estado de tus pedidos", "Track the status of your orders")
    val benefitAddresses get() = pick("Guarda tus direcciones", "Save your addresses")
    val signIn get() = pick("Iniciar sesión", "Sign in")
    val title get() = pick("Bienvenido de nuevo", "Welcome back")
    val subtitle get() = pick("Entra con tu cuenta del Market.", "Sign in with your Market account.")
    val email get() = pick("Correo electrónico", "Email")
    val phone get() = pick("Celular", "Mobile")
    val password get() = pick("Contraseña", "Password")
    val forgot get() = pick("¿Olvidaste tu contraseña?", "Forgot your password?")
    val invalid get() = pick("Correo/celular o contraseña incorrectos.", "Incorrect email/mobile or password.")
    val networkError get() = pick("No pudimos conectarnos. Revisa tu conexión e inténtalo de nuevo.", "We couldn't connect. Check your connection and try again.")
    val needEmail get() = pick("Escribe tu correo para recuperar tu contraseña.", "Enter your email to recover your password.")
    val resetSent get() = pick("Si el correo existe, te enviamos un enlace para cambiar tu contraseña.", "If the email exists, we sent you a link to reset your password.")
    val country get() = pick("País", "Country")
    val createAccount get() = pick("Crear cuenta", "Create account")
    val noAccount get() = pick("¿No tienes cuenta?", "Don't have an account?")
    val fullName get() = pick("Nombre completo", "Full name")
    val document get() = pick("Número de documento", "ID number")
    val department get() = pick("Departamento", "State")
    val city get() = pick("Ciudad", "City")
    val address get() = pick("Dirección", "Address")
    val continueLabel get() = pick("Continuar", "Continue")
    val codeTitle get() = pick("Revisa tu correo", "Check your email")
    fun codeBody(email: String) = pick("Te enviamos un código de 6 dígitos a $email.", "We sent a 6-digit code to $email.")
    val code get() = pick("Código", "Code")
    val resend get() = pick("Reenviar código", "Resend code")
    val resent get() = pick("Te enviamos un código nuevo.", "We sent you a new code.")
    val taken get() = pick("Ya existe una cuenta con", "There's already an account with")
    val required get() = pick("Completa todos los campos.", "Fill in all the fields.")
    val passwordShort get() = pick("La contraseña debe tener al menos 8 caracteres.", "The password must have at least 8 characters.")
    val byEmail get() = pick("Correo", "Email")
    val byPhone get() = pick("Celular", "Mobile")

    // Cuenta
    val myInfo get() = pick("Mis datos", "My details")
    val myOrders get() = pick("Mis pedidos", "My orders")
    val addresses get() = pick("Mis direcciones", "My addresses")
    val recentOrders get() = pick("Pedidos recientes", "Recent orders")
    val languageLabel get() = pick("Idioma", "Language")
    val signOut get() = pick("Cerrar sesión", "Sign out")
    val deleteAccount get() = pick("Eliminar mi cuenta", "Delete my account")
    val deleteTitle get() = pick("¿Eliminar tu cuenta?", "Delete your account?")
    val deleteBody get() = pick("Se borran tus datos, direcciones y favoritos. Escribe tu contraseña para confirmar.", "Your data, addresses and favorites will be deleted. Enter your password to confirm.")
    val delete get() = pick("Eliminar", "Delete")
    val cancel get() = pick("Cancelar", "Cancel")
    val noOrders get() = pick("Aún no tienes pedidos.", "You have no orders yet.")
    val ordersError get() = pick("No pudimos cargar tus pedidos.", "We couldn't load your orders.")
    val retry get() = pick("Reintentar", "Try again")
    val noAddresses get() = pick("Aún no tienes direcciones guardadas. Se guardan al hacer un pedido a domicilio.", "You have no saved addresses yet. They're saved when you place a delivery order.")
    val makeDefault get() = pick("Usar como predeterminada", "Make default")
    val defaultLabel get() = pick("Predeterminada", "Default")
    val products get() = pick("Productos", "Products")
    val payment get() = pick("Forma de pago", "Payment")
    val courier get() = pick("Domiciliario", "Courier")
    val deliveryCode get() = pick("Código de entrega", "Delivery code")
    val deliveryCodeHint get() = pick("Díctaselo al domiciliario solo cuando tengas tu pedido en la mano.", "Tell it to the courier only once you have your order in hand.")
    val cancelOrder get() = pick("Cancelar pedido", "Cancel order")
    val requestCancel get() = pick("Pedir a la tienda que lo cancele", "Ask the store to cancel it")
    val cancelReason get() = pick("¿Por qué quieres cancelarlo?", "Why do you want to cancel it?")
    val cancelPending get() = pick("Le pediste a la tienda que cancele este pedido. Te avisaremos cuando responda.", "You asked the store to cancel this order. We'll let you know when it replies.")
    val cancelRejected get() = pick("La tienda no aceptó cancelar el pedido.", "The store didn't accept canceling the order.")
    val call get() = pick("Llamar", "Call")
    val repeat get() = pick("Repetir pedido", "Order again")
    val scheduled get() = pick("Programado para", "Scheduled for")
}

/** Pestaña Cuenta: bienvenida sin sesión; con sesión, perfil, pedidos y ajustes. */
@Composable
fun AccountScreen(state: MarketState, onLanguage: (AppLanguage) -> Unit) {
    val text = AuthText(state.language)
    val session = state.session
    val customer = session.customer
    val scope = rememberCoroutineScope()
    if (customer == null) {
        AccountWelcome(state)
        return
    }
    var recent by remember(customer.id) { mutableStateOf<List<CustomerPurchase>>(emptyList()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // Foto de perfil: se reduce, se sube a R2 y se guarda en la cuenta.
    val avatarPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val token = session.token
        if (uri != null && token != null) {
            uploading = true
            scope.launch {
                runCatching {
                    val jpeg = jpegFromUri(context, uri, 800) ?: return@runCatching
                    val url = EngagementApi.uploadAvatar(token, jpeg)
                    EngagementApi.updateProfile(token, customer, url)?.let(session::apply)
                }
                uploading = false
            }
        }
    }
    LaunchedEffect(customer.id) {
        session.token?.let { token -> recent = runCatching { OrdersApi.purchases(token) }.getOrDefault(emptyList()).take(3) }
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text(state.text.account, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink) }
        item {
            Card {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.clip(CircleShape).clickable(enabled = !uploading) {
                        avatarPicker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Avatar(customer, 64)
                        if (uploading) CircularProgressIndicator(color = BrandOrange, modifier = Modifier.size(64.dp))
                    }
                    Column {
                        Text(customer.fullName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text(customer.email, fontSize = 14.sp, color = InkMuted)
                        if (customer.phoneLabel.isNotEmpty()) Text(customer.phoneLabel, fontSize = 14.sp, color = InkMuted)
                    }
                }
            }
        }
        if (recent.isNotEmpty()) {
            item { Text(text.recentOrders.uppercase(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkMuted) }
            item {
                Card {
                    recent.forEach { purchase -> PurchaseRow(purchase, state) { state.push(MarketRoute.Purchase(purchase)) } }
                }
            }
        }
        item {
            Card {
                MenuRow(Icons.Outlined.ShoppingBag, text.myOrders) { state.push(MarketRoute.MyOrders) }
                HorizontalDivider(color = Color.Black.copy(alpha = 0.06f))
                MenuRow(Icons.Outlined.LocationOn, text.addresses) { state.push(MarketRoute.Addresses) }
                HorizontalDivider(color = Color.Black.copy(alpha = 0.06f))
                MenuRow(Icons.Outlined.Receipt, EngagementText(state.language).myProofs) { state.push(MarketRoute.Proofs) }
                HorizontalDivider(color = Color.Black.copy(alpha = 0.06f))
                MenuRow(Icons.Outlined.Description, EngagementText(state.language).billing) { state.push(MarketRoute.Billing) }
            }
        }
        item {
            Card {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Language, null, tint = Ink)
                    Text(text.languageLabel, fontSize = 15.sp, color = Ink, modifier = Modifier.weight(1f))
                    AppLanguage.entries.forEach { language ->
                        Segment(language.label, language == state.language) { onLanguage(language) }
                    }
                }
            }
        }
        item {
            OutlinedButton(onClick = { session.signOut(); scope.launch { state.favorites.reload(null) } }, modifier = Modifier.fillMaxWidth()) {
                Text(text.signOut, color = SaleRed)
            }
        }
        item {
            TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) { Text(text.deleteAccount, color = SaleRed) }
        }
    }
    if (confirmDelete) DeleteAccountDialog(state) { confirmDelete = false }
}

@Composable
private fun DeleteAccountDialog(state: MarketState, onClose: () -> Unit) {
    val text = AuthText(state.language)
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(text.deleteTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text.deleteBody)
                Field(password, text.password, KeyboardType.Password, password = true) { password = it }
                error?.let { Text(it, color = SaleRed) }
            }
        },
        confirmButton = {
            TextButton(enabled = password.isNotBlank() && !working, onClick = {
                working = true
                scope.launch {
                    val problem = state.session.deleteAccount(password)
                    working = false
                    if (problem == null) onClose() else error = if (problem == "network") text.networkError else problem
                }
            }) { Text(text.delete, color = SaleRed) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(text.cancel) } },
    )
}

@Composable
private fun Avatar(customer: MarketCustomer, size: Int) {
    if (!customer.avatarUrl.isNullOrBlank()) {
        RemoteImage(customer.avatarUrl, Modifier.size(size.dp).clip(CircleShape), Icons.Outlined.Person)
    } else {
        Box(Modifier.size(size.dp).clip(CircleShape).background(BrandOrange), contentAlignment = Alignment.Center) {
            Text(customer.initial, color = Color.White, fontSize = (size / 2.4).sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, null, tint = Ink)
        Text(label, fontSize = 15.sp, color = Ink, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, null, tint = InkMuted)
    }
}

@Composable
private fun ActionRow(label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = BrandOrange, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, null, tint = InkMuted)
    }
}

/** Sin sesión: beneficios de la cuenta, entrar y crear cuenta. */
@Composable
private fun AccountWelcome(state: MarketState) {
    val text = AuthText(state.language)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(text.welcomeTitle, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(text.welcomeBody, fontSize = 16.sp, color = InkMuted)
        listOf(text.benefitOrders, text.benefitTrack, text.benefitAddresses).forEach { benefit ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.CheckCircle, null, tint = BrandGreen)
                Text(benefit, fontSize = 15.sp, color = Ink)
            }
        }
        Button(
            onClick = { state.push(MarketRoute.Login) },
            colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        ) { Text(text.signIn, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        OutlinedButton(onClick = { state.push(MarketRoute.Register) }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
            Text(text.createAccount, fontSize = 16.sp, color = BrandOrange)
        }
    }
}

/** Iniciar sesión con correo o celular y contraseña; recuperar contraseña. */
@Composable
fun LoginScreen(state: MarketState) {
    val text = AuthText(state.language)
    val scope = rememberCoroutineScope()
    var byPhone by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var country by remember { mutableStateOf(DialCountry.all.first()) }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var showCountries by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        InnerTopBar(text.signIn, state)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(text.title, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(text.subtitle, fontSize = 16.sp, color = InkMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Segment(text.byEmail, !byPhone, Modifier.weight(1f)) { byPhone = false }
                Segment(text.byPhone, byPhone, Modifier.weight(1f)) { byPhone = true }
            }
            if (byPhone) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Segment("${country.flag} ${country.dialCode}", false) { showCountries = true }
                    Box(Modifier.weight(1f)) { Field(phone, text.phone, KeyboardType.Phone) { phone = it } }
                }
            } else {
                Field(email, text.email, KeyboardType.Email) { email = it }
            }
            Field(password, text.password, KeyboardType.Password, password = true) { password = it }
            message?.let { Text(it, color = SaleRed, fontSize = 14.sp) }
            info?.let { Text(it, color = BrandGreen, fontSize = 14.sp) }
            Button(
                enabled = !working && password.isNotBlank() && (if (byPhone) phone.isNotBlank() else email.isNotBlank()),
                onClick = {
                    working = true
                    message = null
                    scope.launch {
                        runCatching {
                            if (byPhone) state.session.signIn(country, phone, password) else state.session.signIn(email, password)
                        }.onSuccess {
                            state.session.token?.let { state.favorites.attach(it) }
                            state.pop()
                        }.onFailure { error ->
                            message = if (error is LoginException && error.network) text.networkError else text.invalid
                        }
                        working = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                if (working) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp)) else Text(text.signIn, fontSize = 16.sp)
            }
            if (!byPhone) {
                TextButton(onClick = {
                    if (email.isBlank()) {
                        message = text.needEmail
                        return@TextButton
                    }
                    scope.launch {
                        state.session.requestPasswordReset(email, state.language.code)
                        message = null
                        info = text.resetSent
                    }
                }) { Text(text.forgot, color = BrandOrange) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text.noAccount, color = InkMuted)
                TextButton(onClick = { state.pop(); state.push(MarketRoute.Register) }) { Text(text.createAccount, color = BrandOrange, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
    if (showCountries) CountryDialog(text.country, onClose = { showCountries = false }) { country = it }
}

@Composable
fun CountryDialog(title: String, onClose: () -> Unit, onPick: (DialCountry) -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            LazyColumn {
                items(DialCountry.all) { option ->
                    Text(
                        "${option.flag}  ${option.name}  ${option.dialCode}",
                        fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth().clickable { onPick(option); onClose() }.padding(vertical = 10.dp),
                    )
                }
            }
        },
        confirmButton = {},
    )
}

/** Crear cuenta: datos, verificación del correo con un código y contraseña. */
@Composable
fun RegisterScreen(state: MarketState) {
    val text = AuthText(state.language)
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf(RegisterData()) }
    var codeStep by rememberSaveable { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var showCountries by remember { mutableStateOf(false) }
    val country = DialCountry.all.firstOrNull { it.iso2 == data.countryIso } ?: DialCountry.all.first()

    fun update(change: RegisterData.() -> Unit) {
        data = data.copy().apply(change)
        message = null
    }

    Column(Modifier.fillMaxSize()) {
        InnerTopBar(text.createAccount, state)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!codeStep) {
                Field(data.fullName, text.fullName) { update { fullName = it } }
                Field(data.documentNumber, text.document, KeyboardType.Number) { update { documentNumber = it } }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Segment("${country.flag} ${country.dialCode}", false) { showCountries = true }
                    Box(Modifier.weight(1f)) { Field(data.phone, text.phone, KeyboardType.Phone) { update { phone = it } } }
                }
                Field(data.department, text.department) { update { department = it } }
                Field(data.city, text.city) { update { city = it } }
                Field(data.address, text.address) { update { address = it } }
                Field(data.email, text.email, KeyboardType.Email) { update { email = it } }
                Field(data.password, text.password, KeyboardType.Password, password = true) { update { password = it } }
            } else {
                Text(text.codeTitle, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(text.codeBody(data.email.trim()), fontSize = 15.sp, color = InkMuted)
                Field(code, text.code, KeyboardType.Number) { code = it.filter(Char::isDigit).take(6) }
                TextButton(onClick = {
                    scope.launch {
                        val problem = state.session.requestRegistrationCode(data.email, state.language.code)
                        if (problem == null) info = text.resent else message = if (problem == "network") text.networkError else problem
                    }
                }) { Text(text.resend, color = BrandOrange) }
            }
            message?.let { Text(it, color = SaleRed, fontSize = 14.sp) }
            info?.let { Text(it, color = BrandGreen, fontSize = 14.sp) }
            Button(
                enabled = !working,
                onClick = {
                    message = null
                    info = null
                    scope.launch {
                        working = true
                        if (!codeStep) {
                            val fields = listOf(data.fullName, data.documentNumber, data.phone, data.city, data.address, data.email, data.password)
                            when {
                                fields.any { it.isBlank() } -> message = text.required
                                data.password.length < 8 -> message = text.passwordShort
                                else -> {
                                    // Documento, celular y correo no pueden estar ya registrados.
                                    val taken = when {
                                        state.session.exists("documentNumber", data.documentNumber.trim()) -> text.document
                                        state.session.exists("phone", data.phone.trim(), data.countryIso) -> text.phone
                                        state.session.exists("email", data.email.trim()) -> text.email
                                        else -> null
                                    }
                                    if (taken != null) {
                                        message = "${text.taken} ${taken.lowercase()}."
                                    } else {
                                        val problem = state.session.requestRegistrationCode(data.email, state.language.code)
                                        if (problem == null) codeStep = true else message = if (problem == "network") text.networkError else problem
                                    }
                                }
                            }
                        } else {
                            val problem = state.session.verifyRegistrationCode(data.email, code)
                            if (problem != null) {
                                message = if (problem == "network") text.networkError else problem
                            } else {
                                runCatching { state.session.register(data) }
                                    .onSuccess {
                                        state.session.token?.let { state.favorites.attach(it) }
                                        state.pop()
                                    }
                                    .onFailure { error ->
                                        val reason = (error as? RegisterException)?.message
                                        message = if (reason == null || reason == "network") text.networkError else reason
                                        if ((error as? RegisterException)?.field != null) codeStep = false
                                    }
                            }
                        }
                        working = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                if (working) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                else Text(if (codeStep) text.createAccount else text.continueLabel, fontSize = 16.sp)
            }
        }
    }
    if (showCountries) CountryDialog(text.country, onClose = { showCountries = false }) { option -> update { countryIso = option.iso2 } }
}

/** Fila de un pedido: foto, tienda, número, estado y total. */
@Composable
fun PurchaseRow(purchase: CustomerPurchase, state: MarketState, onClick: () -> Unit) {
    val order = OrderText(state.language)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RemoteImage(purchase.photo ?: purchase.storeLogoUrl, Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)), Icons.Outlined.ShoppingBag)
        Column(Modifier.weight(1f)) {
            Text("${purchase.storeName.titleCase()} ${purchase.numberLabel}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 1)
            Text(order.stage(purchase.stage), fontSize = 13.sp, color = if (purchase.isActive) BrandGreen else InkMuted, maxLines = 1)
        }
        Text(Money.format(purchase.total), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
    }
}

/** Mis pedidos: en curso primero; se actualiza al deslizar hacia abajo. */
@Composable
fun MyOrdersScreen(state: MarketState) {
    val text = AuthText(state.language)
    val scope = rememberCoroutineScope()
    var purchases by remember { mutableStateOf<List<CustomerPurchase>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    suspend fun load() {
        val token = state.session.token ?: return
        runCatching { OrdersApi.purchases(token) }
            .onSuccess { purchases = it; failed = false }
            .onFailure { failed = purchases == null }
    }
    LaunchedEffect(Unit) { load() }
    Column(Modifier.fillMaxSize()) {
        InnerTopBar(text.myOrders, state)
        val list = purchases
        when {
            failed -> CenteredMessage(text.ordersError, action = text.retry) { scope.launch { load() } }
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BrandOrange) }
            list.isEmpty() -> CenteredMessage(text.noOrders)
            else -> PullToRefreshBox(isRefreshing = refreshing, onRefresh = { scope.launch { refreshing = true; load(); refreshing = false } }) {
                val sorted = list.sortedByDescending { it.isActive }
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sorted, key = { it.kind + it.id }) { purchase ->
                        Box(Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White).padding(horizontal = 12.dp, vertical = 4.dp)) {
                            PurchaseRow(purchase, state) { state.push(MarketRoute.Purchase(purchase)) }
                        }
                    }
                }
            }
        }
    }
}

/** Detalle de un pedido: estado por etapas, códigos, domiciliario, productos, cancelar y repetir. */
@Composable
fun PurchaseDetailScreen(initial: CustomerPurchase, state: MarketState) {
    val text = AuthText(state.language)
    val order = OrderText(state.language)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var purchase by remember(initial.id) { mutableStateOf(initial) }
    var askCancel by remember { mutableStateOf(false) }
    var showChat by remember { mutableStateOf(false) }
    var showProof by remember { mutableStateOf(false) }
    var rateCourier by remember { mutableStateOf(false) }
    var rateStore by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    val engagement = EngagementText(state.language)
    // Chat de la entrega o, antes de que la tienda lo cobre, del pedido.
    val chatTarget: ChatTarget? = purchase.delivery?.id?.let { ChatTarget.Delivery(it) }
        ?: if (purchase.kind == "pedido") ChatTarget.Order(purchase.id) else null

    // Se pone al día cada 15 segundos mientras siga en curso.
    LaunchedEffect(initial.id) {
        while (purchase.isActive) {
            kotlinx.coroutines.delay(15_000)
            val token = state.session.token ?: break
            runCatching { OrdersApi.purchases(token) }.getOrNull()?.firstOrNull { it.id == initial.id && it.storeId == initial.storeId }?.let { purchase = it }
        }
    }

    Column(Modifier.fillMaxSize()) {
        InnerTopBar("${purchase.storeName.titleCase()} ${purchase.numberLabel}", state)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card {
                Text(order.stage(purchase.stage), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (purchase.stage == PurchaseStage.CANCELLED) SaleRed else BrandGreen)
                Text(OrderDate.short(purchase.date, state.language), fontSize = 13.sp, color = InkMuted)
                purchase.scheduledFor?.let { Text("${text.scheduled} ${OrderDate.short(it, state.language)}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = BrandOrange) }
                if (purchase.stage != PurchaseStage.CANCELLED) {
                    val steps = if (purchase.orderType == "domicilio") {
                        listOf(PurchaseStage.SENT, PurchaseStage.ACCEPTED, PurchaseStage.PREPARING, PurchaseStage.READY, PurchaseStage.ON_THE_WAY, PurchaseStage.DELIVERED)
                    } else {
                        listOf(PurchaseStage.SENT, PurchaseStage.ACCEPTED, PurchaseStage.PREPARING, PurchaseStage.READY, PurchaseStage.COMPLETED)
                    }
                    val reached = steps.indexOf(purchase.stage).let { if (it < 0) steps.size - 1 else it }
                    steps.forEachIndexed { index, step ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                if (index <= reached) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                null,
                                tint = if (index <= reached) BrandGreen else InkMuted.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp),
                            )
                            Text(order.stage(step), fontSize = 15.sp, color = if (index <= reached) Ink else InkMuted, fontWeight = if (index == reached) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
                purchase.cancellation?.let { cancellation ->
                    when {
                        cancellation.isPending -> Text(text.cancelPending, fontSize = 14.sp, color = BrandOrange)
                        cancellation.isRejected -> Text(text.cancelRejected + (cancellation.storeNote?.let { " $it" } ?: ""), fontSize = 14.sp, color = SaleRed)
                    }
                }
            }
            // Mapa en vivo: el domiciliario, la tienda y tu dirección, con la ruta por calles.
            val liveCourier = purchase.delivery?.courierLocation ?: purchase.courierLocation
            val liveDestination = purchase.delivery?.destination ?: purchase.destination
            if (purchase.isActive && purchase.orderType == "domicilio" && (liveCourier != null || liveDestination?.lat != null)) {
                Card { LiveDeliveryMap(liveCourier, purchase.storeLocation, liveDestination, state.language) }
            }
            purchase.pickupCode?.takeIf { it.isNotBlank() && purchase.isActive }?.let { CodeCard(order.pickupCodeTitle, it, order.pickupCodeHint) }
            purchase.delivery?.deliveryCode?.takeIf { it.isNotBlank() && purchase.isActive }?.let { CodeCard(text.deliveryCode, it, text.deliveryCodeHint) }
            val courierName = purchase.delivery?.courierName ?: purchase.courier?.name
            val courierPhone = purchase.delivery?.courierPhone ?: purchase.courier?.phone
            if (courierName != null) {
                Card {
                    Text(text.courier, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RemoteImage(purchase.delivery?.courierPhotoUrl ?: purchase.courier?.photoUrl, Modifier.size(44.dp).clip(CircleShape), Icons.Outlined.Person)
                        Text(courierName, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.weight(1f))
                        if (!courierPhone.isNullOrBlank()) {
                            TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$courierPhone"))) }) {
                                Icon(Icons.Rounded.Phone, null, tint = BrandGreen, modifier = Modifier.size(18.dp))
                                Text(" ${text.call}", color = BrandGreen)
                            }
                        }
                    }
                }
            }
            Card {
                Text(text.products, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                purchase.items.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RemoteImage(item.imageUrl, Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)))
                        Text("${item.quantity} × ${item.description}", fontSize = 14.sp, color = Ink, modifier = Modifier.weight(1f))
                        Text(Money.format(item.unitPrice * item.quantity), fontSize = 14.sp, color = Ink)
                    }
                }
                Row {
                    Text(order.total, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                    Text(Money.format(purchase.total), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
                PaymentMethodKind.from(purchase.paymentMethod)?.let { Text("${text.payment}: ${it.label(state.language)}", fontSize = 14.sp, color = InkMuted) }
            }
            notice?.let { Text(it, color = BrandGreen, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
            Card {
                if (chatTarget != null && purchase.stage != PurchaseStage.CANCELLED) {
                    ActionRow(engagement.chat + ((purchase.delivery?.courierMessages ?: purchase.chatMessages)?.takeIf { it > 0 }?.let { " ($it)" } ?: "")) { showChat = true }
                }
                if (purchase.stage != PurchaseStage.CANCELLED && PaymentMethodKind.from(purchase.paymentMethod)?.isQr == true) {
                    ActionRow(engagement.sendProof) { showProof = true }
                }
                if (purchase.stage != PurchaseStage.CANCELLED) {
                    ActionRow(engagement.claim) { state.push(MarketRoute.Claim(purchase)) }
                }
                val delivery = purchase.delivery
                if (delivery?.id != null && delivery.status == "entregado" && delivery.rating == null && delivery.courierName != null) {
                    ActionRow(engagement.rateCourier) { rateCourier = true }
                }
                if (purchase.stage == PurchaseStage.DELIVERED || purchase.stage == PurchaseStage.COMPLETED) {
                    ActionRow(engagement.rateStore) { rateStore = true }
                }
            }
            if (purchase.canCancel) {
                OutlinedButton(onClick = { askCancel = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (purchase.cancelsImmediately) text.cancelOrder else text.requestCancel, color = SaleRed)
                }
            }
            if (!purchase.isActive && purchase.items.any { !it.code.isNullOrBlank() }) {
                Button(
                    onClick = {
                        val lines = purchase.items.filter { !it.code.isNullOrBlank() && it.quantity > 0 }
                            .map { CartLine(it.code!!, it.description, it.unitPrice, it.quantity, it.imageUrl) }
                        state.cart.repeatPurchase(purchase.storeId, purchase.storeName.titleCase(), lines)
                        state.tab = HubTab.CART
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(text.repeat) }
            }
        }
    }
    if (showChat && chatTarget != null) OrderChatDialog(state, chatTarget) { showChat = false }
    if (showProof) SendProofDialog(state, purchase) { sent -> showProof = false; if (sent) notice = engagement.proofSent }
    if (rateCourier) {
        RatingDialog(engagement.rateCourier, state.language, { rateCourier = false }) { stars, comment ->
            val token = state.session.token ?: return@RatingDialog false
            val deliveryId = purchase.delivery?.id ?: return@RatingDialog false
            val ok = runCatching { EngagementApi.rateDelivery(token, deliveryId, stars, comment) }.getOrNull()?.success == true
            if (ok) {
                notice = engagement.thanks
                runCatching { OrdersApi.purchases(token) }.getOrNull()?.firstOrNull { it.id == purchase.id && it.storeId == purchase.storeId }?.let { purchase = it }
            }
            ok
        }
    }
    if (rateStore) {
        RatingDialog(engagement.rateStore, state.language, { rateStore = false }) { stars, comment ->
            val token = state.session.token ?: return@RatingDialog false
            val ok = runCatching { EngagementApi.rateStore(token, purchase.storeId, stars, comment) }.getOrNull()?.success == true
            if (ok) notice = engagement.thanks
            ok
        }
    }
    if (askCancel) {
        var reason by remember { mutableStateOf("") }
        var working by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { askCancel = false },
            title = { Text(if (purchase.cancelsImmediately) text.cancelOrder else text.requestCancel) },
            text = { Field(reason, text.cancelReason) { reason = it } },
            confirmButton = {
                TextButton(enabled = reason.isNotBlank() && !working, onClick = {
                    val token = state.session.token ?: return@TextButton
                    working = true
                    scope.launch {
                        runCatching { OrdersApi.cancelOrder(token, purchase.kind, purchase.id, reason.trim()) }
                        runCatching { OrdersApi.purchases(token) }.getOrNull()?.firstOrNull { it.id == purchase.id && it.storeId == purchase.storeId }?.let { purchase = it }
                        working = false
                        askCancel = false
                    }
                }) { Text(text.cancelOrder, color = SaleRed) }
            },
            dismissButton = { TextButton(onClick = { askCancel = false }) { Text(text.cancel) } },
        )
    }
}

@Composable
private fun CodeCard(title: String, code: String, hint: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BrandGreenTint).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = BrandGreen)
        Text(code, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Ink, letterSpacing = 6.sp)
        Text(hint, fontSize = 13.sp, color = InkMuted, textAlign = TextAlign.Center)
    }
}

/** Mis direcciones: ver, elegir la predeterminada y borrar. */
@Composable
fun AddressesScreen(state: MarketState) {
    val text = AuthText(state.language)
    val scope = rememberCoroutineScope()
    var addresses by remember { mutableStateOf<List<SavedAddress>?>(null) }
    suspend fun load() {
        addresses = state.session.token?.let { OrdersApi.addresses(it) }.orEmpty()
    }
    LaunchedEffect(Unit) { load() }
    Column(Modifier.fillMaxSize()) {
        InnerTopBar(text.addresses, state)
        val list = addresses
        when {
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BrandOrange) }
            list.isEmpty() -> CenteredMessage(text.noAddresses)
            else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list, key = { it.id }) { saved ->
                    Card {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                if (saved.label.isNotBlank()) Text(saved.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                                Text(saved.address, fontSize = 15.sp, color = Ink)
                                Text(listOf(saved.city, saved.department).filter { it.isNotBlank() }.joinToString(", "), fontSize = 13.sp, color = InkMuted)
                            }
                            androidx.compose.material3.IconButton(onClick = {
                                scope.launch {
                                    state.session.token?.let { OrdersApi.deleteAddress(it, saved.id) }
                                    load()
                                }
                            }) { Icon(Icons.Outlined.Delete, text.delete, tint = SaleRed) }
                        }
                        if (saved.isDefault) {
                            Text(text.defaultLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BrandGreen)
                        } else {
                            TextButton(onClick = {
                                scope.launch {
                                    state.session.token?.let { OrdersApi.saveAddress(it, saved.id, saved.label, saved.address, saved.city, saved.department, true) }
                                    load()
                                }
                            }) { Text(text.makeDefault, color = BrandOrange) }
                        }
                    }
                }
            }
        }
    }
}

