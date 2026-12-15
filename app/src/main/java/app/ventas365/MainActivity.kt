package app.ventas365

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import app.ventas365.courier.CourierHub
import app.ventas365.market.MarketHub
import app.ventas365.ui.theme.BrandViolet
import app.ventas365.ui.theme.Ventas365Theme
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

// Cuánto se mantiene la pantalla de inicio con el logo.
private const val SPLASH_MILLIS = 1500L

class MainActivity : ComponentActivity(), WebHost {
    // Un solo WebView para toda la vida de la actividad: volver al inicio y
    // entrar otra vez a la misma sección no recarga la página.
    private val web by lazy { StoreWebView(this, this) }
    private val languages by lazy { LanguageStore(this) }

    private var pendingPermission: ((Boolean) -> Unit)? = null
    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            val callback = pendingPermission
            pendingPermission = null
            // Ubicación pide exacta y aproximada: basta con que se conceda una.
            callback?.invoke(result.values.any { it })
        }

    // Sección pedida desde fuera (al tocar un aviso de Domicilios).
    private var requestedSection by mutableStateOf<Section?>(null)

    private var pendingFiles: ValueCallback<Array<Uri>>? = null
    private val fileLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val callback = pendingFiles
            pendingFiles = null
            callback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data))
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        val startedAt = SystemClock.elapsedRealtime()
        installSplashScreen().setKeepOnScreenCondition { SystemClock.elapsedRealtime() - startedAt < SPLASH_MILLIS }
        super.onCreate(savedInstanceState)
        // Fondo claro en toda la app: íconos oscuros en las barras del sistema.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        requestedSection = sectionFrom(intent)
        openSharedLink(intent)
        setContent {
            Ventas365Theme {
                var section by rememberSaveable { mutableStateOf<Section?>(null) }
                val requested = requestedSection
                LaunchedEffect(requested) {
                    if (requested != null) {
                        section = requested
                        requestedSection = null
                    }
                }
                val current = section
                val language = languages.current
                if (current == null) {
                    HomeScreen(language = language, onLanguage = languages::select, onOpen = { section = it })
                } else if (current == Section.MARKET) {
                    // Market nativo (como la app iOS): el pedido se arma en la app.
                    MarketHub(language = language, onLanguage = languages::select, onNavigate = { section = it })
                } else if (current == Section.DOMICILIOS) {
                    // Domicilios nativo: disponibles, recoger, entregar e historial.
                    CourierHub(
                        language = language,
                        onStartShift = ::startCourierShift,
                        onStopShift = ::stopCourierShift,
                        onOpenWeb = { path ->
                            // El registro (datos, foto y documento) se hace en el sitio.
                            runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.BASE_URL + language.urlPrefix + path))) }
                        },
                        onNavigate = { section = it },
                    )
                } else {
                    WebSectionScreen(web = web, section = current, language = language, onNavigate = { section = it })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        sectionFrom(intent)?.let { requestedSection = it }
        openSharedLink(intent)
    }

    /** Producto o pedido compartido (ventas365.app/tiendas/…?producto=…, /c/…): abre el Market. */
    private fun openSharedLink(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val link = app.ventas365.market.ShareLinks.parse(intent.data) ?: return
        app.ventas365.market.MarketLinkInbox.pending = link
        requestedSection = Section.MARKET
    }

    private fun sectionFrom(intent: Intent?): Section? =
        intent?.getStringExtra(CourierService.EXTRA_SECTION)?.let { name -> Section.entries.firstOrNull { it.name == name } }

    override fun onResume() {
        super.onResume()
        inForeground = true
    }

    override fun onPause() {
        inForeground = false
        // Guarda en disco las cookies de Negocios para no perder la sesión si
        // el sistema cierra la app.
        android.webkit.CookieManager.getInstance().flush()
        super.onPause()
    }

    // --- Domicilios ---

    override fun startCourierShift(shift: ShiftConfig) {
        val location = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        requestPermissions(location) { granted ->
            if (!granted) return@requestPermissions
            // Avisos (Android 13+): si los niega, el turno sigue igual.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS)) { CourierService.start(this, shift) }
            } else {
                CourierService.start(this, shift)
            }
        }
    }

    override fun stopCourierShift() = CourierService.stop(this)

    override fun keepScreenOn(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun vibrate(pattern: String) = CourierService.vibrate(this, pattern)

    override fun notify(title: String, body: String) = CourierService.notify(this, title, body)

    override fun requestPermissions(permissions: Array<String>, onResult: (granted: Boolean) -> Unit) {
        val alreadyGranted = permissions.any {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
        if (alreadyGranted) {
            onResult(true)
            return
        }
        // Si ya había una solicitud en curso, la anterior se da por negada.
        pendingPermission?.invoke(false)
        pendingPermission = onResult
        permissionLauncher.launch(permissions)
    }

    override fun pickFiles(intent: Intent, callback: ValueCallback<Array<Uri>>) {
        pendingFiles?.onReceiveValue(null)
        pendingFiles = callback
        try {
            fileLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            pendingFiles = null
            callback.onReceiveValue(null)
        }
    }

    // Google no deja iniciar sesión dentro de un WebView. Se usa la cuenta de
    // Google del teléfono y se le entrega al sitio el mismo token que le
    // daría el botón web (pedido para el cliente OAuth web del sitio).
    override fun signInWithGoogle() {
        lifecycleScope.launch {
            try {
                val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build()
                val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val credential = CredentialManager.create(this@MainActivity).getCredential(this@MainActivity, request).credential
                if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    web.deliverGoogleCredential(GoogleIdTokenCredential.createFrom(credential.data).idToken)
                } else {
                    web.deliverGoogleError("failed")
                }
            } catch (_: GetCredentialCancellationException) {
                web.deliverGoogleError("cancelled")
            } catch (_: GetCredentialException) {
                web.deliverGoogleError("failed")
            }
        }
    }

    override fun shareText(title: String, text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        if (title.isNotBlank()) send.putExtra(Intent.EXTRA_SUBJECT, title)
        startActivity(Intent.createChooser(send, title.ifBlank { null }))
    }

    override fun languageChanged(language: AppLanguage) = languages.select(language)

    override fun openSection(section: Section) {
        requestedSection = section
    }

    companion object {
        /** El servicio del turno solo notifica cuando la app no está a la vista. */
        @Volatile
        var inForeground = false
            private set
    }

    override fun onDestroy() {
        pendingFiles?.onReceiveValue(null)
        pendingFiles = null
        super.onDestroy()
    }
}
