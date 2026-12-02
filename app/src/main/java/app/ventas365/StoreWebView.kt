package app.ventas365

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject

/** Las entradas de la app: cada una abre su parte del sitio. */
enum class Section(val path: String) {
    MARKET("/"),
    NEGOCIOS("/negocios"),
    DOMICILIOS("/domicilios"),
}

/** Lo que el WebView necesita de la actividad (permisos, selector de archivos, cuentas). */
interface WebHost {
    fun requestPermissions(permissions: Array<String>, onResult: (granted: Boolean) -> Unit)
    fun pickFiles(intent: Intent, callback: ValueCallback<Array<Uri>>)
    fun signInWithGoogle()
    fun shareText(title: String, text: String)

    /** La persona cambió de idioma desde el encabezado del sitio. */
    fun languageChanged(language: AppLanguage)

    /** Domicilios: el domiciliario se conectó (ubicación y avisos en segundo plano). */
    fun startCourierShift(shift: ShiftConfig)

    fun stopCourierShift()

    /** Pantalla encendida mientras hay pedidos en curso. */
    fun keepScreenOn(on: Boolean)

    /** Vibración y avisos locales que pide la página de Domicilios. */
    fun vibrate(pattern: String)

    fun notify(title: String, body: String)

    /** El sitio pide cambiar de sección (Market y Domicilios son nativos). */
    fun openSection(section: Section)
}

/**
 * El WebView del sitio y todo lo que un navegador hace solo y un WebView no:
 * enlaces externos, permisos de cámara y ubicación, subir archivos, compartir
 * y el inicio de sesión con Google (que Google bloquea dentro de un WebView,
 * así que se hace con la cuenta del teléfono y se le entrega el token al sitio).
 */
@SuppressLint("SetJavaScriptEnabled")
class StoreWebView(context: Context, private val host: WebHost) {
    private val baseUri: Uri = Uri.parse(BuildConfig.BASE_URL)
    private val siteHosts = setOf(baseUri.host, "www.${baseUri.host}")

    val view = WebView(context)

    /** 0..100 mientras carga la página. */
    var progress by mutableIntStateOf(0)
        private set

    /** La página principal no cargó (sin conexión, sitio caído). */
    var failed by mutableStateOf(false)
        private set

    /** Ruta del sitio a la vista (sin /en), también en las navegaciones internas del sitio. */
    var currentPath by mutableStateOf("")
        private set

    /** Landing de Negocios y sus páginas públicas: la app pone su barra, menú y pie nativos. */
    val isPublicPage: Boolean
        get() = currentPath.startsWith("/negocios") || currentPath == "/que-es-ventas365" || currentPath == "/privacidad"

    private var section: Section? = null
    private var language: AppLanguage? = null
    private var clearHistoryOnLoad = false

    // Pagos (Wompi): el checkout salta por páginas del banco y vuelve al
    // sitio. Todo ese recorrido se queda aquí adentro para no perder la sesión.
    private var inPaymentFlow = false

    init {
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true // la sesión y el carrito viven en localStorage
            setSupportMultipleWindows(true) // target="_blank" pasa por onCreateWindow
            setGeolocationEnabled(true)
            mediaPlaybackRequiresUserGesture = true
            // El sitio lo usa para ocultar lo que no aplica dentro de la app.
            userAgentString = "$userAgentString Ventas365App/${BuildConfig.VERSION_NAME}"
        }
        android.webkit.CookieManager.getInstance().setAcceptCookie(true)
        view.addJavascriptInterface(Bridge(), "Ventas365Android")
        view.webViewClient = Client()
        view.webChromeClient = Chrome()
        view.setDownloadListener { url, _, _, _, _ -> openExternal(Uri.parse(url)) }

        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(view, PAGE_SCRIPT, siteHosts.map { "https://$it" }.toSet())
        }
    }

    /**
     * Abre la sección; si ya estaba abierta en ese idioma, se queda donde el
     * usuario la dejó.
     */
    fun open(target: Section, inLanguage: AppLanguage) {
        if (section == target && language == inLanguage && !failed) return
        section = target
        language = inLanguage
        clearHistoryOnLoad = true
        failed = false
        view.loadUrl(sectionUrl(target, inLanguage))
    }

    // El idioma va en la ruta (/en) y además en ?idioma=, que le dice al sitio
    // que esa es la elección de la persona (reemplaza la que tuviera guardada).
    private fun sectionUrl(target: Section, inLanguage: AppLanguage): String {
        val path = (inLanguage.urlPrefix + target.path).trimEnd('/')
        return "${BuildConfig.BASE_URL}${path.ifEmpty { "/" }}?idioma=${inLanguage.code}"
    }

    /** @return false si ya no hay a dónde retroceder dentro del sitio. */
    fun goBack(): Boolean {
        if (failed || !view.canGoBack()) return false
        view.goBack()
        return true
    }

    fun reload() {
        failed = false
        val current = section
        if (view.url.isNullOrBlank() && current != null) {
            view.loadUrl(sectionUrl(current, language ?: AppLanguage.ES))
        } else {
            view.reload()
        }
    }

    /** Acción de la landing desde la barra o el menú nativos: 'createStore', 'storeLogin' o 'go' (con id). */
    fun sendLandingAction(action: String, id: String? = null) {
        val detail = JSONObject().put("action", action)
        if (id != null) detail.put("id", id)
        view.evaluateJavascript("window.dispatchEvent(new CustomEvent('ventas365-native-action',{detail:$detail}))", null)
    }

    /** Abre una página del sitio (Qué es Ventas365, privacidad…). */
    fun openPath(path: String, inLanguage: AppLanguage) {
        section = null
        language = inLanguage
        failed = false
        view.loadUrl("${BuildConfig.BASE_URL}${inLanguage.urlPrefix}$path?idioma=${inLanguage.code}")
    }

    /** Cambia el idioma y recarga la sección en ese idioma. */
    fun switchLanguage(newLanguage: AppLanguage, target: Section) {
        host.languageChanged(newLanguage)
        section = null
        open(target, newLanguage)
    }

    fun deliverGoogleCredential(idToken: String) = dispatch("ventas365-google-credential", "credential", idToken)

    fun deliverGoogleError(reason: String) = dispatch("ventas365-google-error", "reason", reason)

    private fun dispatch(event: String, key: String, value: String) {
        val detail = JSONObject().put(key, value)
        view.evaluateJavascript("window.dispatchEvent(new CustomEvent('$event',{detail:$detail}))", null)
    }

    private fun isSite(uri: Uri?): Boolean = uri?.scheme == "https" && uri.host in siteHosts

    /** @return true si la navegación se resolvió por fuera del WebView. */
    private fun route(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") {
            if (isSite(uri)) {
                inPaymentFlow = false
                return false
            }
            if (uri.host?.endsWith("wompi.co") == true) inPaymentFlow = true
            if (inPaymentFlow) return false
            openExternal(uri)
            return true
        }
        if (scheme == "intent") openIntentUri(uri.toString()) else openExternal(uri) // tel:, mailto:, whatsapp:, geo:…
        return true
    }

    private fun openExternal(uri: Uri) {
        try {
            view.context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            // No hay app para ese enlace: no se hace nada.
        }
    }

    private fun openIntentUri(raw: String) {
        val intent = runCatching { Intent.parseUri(raw, Intent.URI_INTENT_SCHEME) }.getOrNull() ?: return
        // Un enlace no puede elegir a qué componente interno le llega.
        intent.addCategory(Intent.CATEGORY_BROWSABLE)
        intent.component = null
        intent.selector = null
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            view.context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            intent.getStringExtra("browser_fallback_url")?.let { openExternal(Uri.parse(it)) }
        }
    }

    private inner class Client : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = route(request.url)

        // El sitio cambia de página sin recargar (pushState): aquí se ve cada ruta.
        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
            val path = url?.let(Uri::parse)?.path.orEmpty()
            currentPath = if (path == "/en" || path.startsWith("/en/")) path.removePrefix("/en").ifEmpty { "/" } else path
        }

        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT) && isSite(url?.let(Uri::parse))) {
                view.evaluateJavascript(PAGE_SCRIPT, null)
            }
        }

        override fun onPageFinished(view: WebView, url: String?) {
            if (clearHistoryOnLoad) {
                clearHistoryOnLoad = false
                view.clearHistory()
            }
            // El selector de idioma del sitio recarga en la otra dirección
            // (/en o sin prefijo): la app toma ese idioma como el elegido.
            val uri = url?.let(Uri::parse)
            if (isSite(uri) && !failed) {
                val shown = AppLanguage.fromPath(uri?.path)
                if (shown != language) {
                    language = shown
                    host.languageChanged(shown)
                }
            }
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) failed = true
        }
    }

    private inner class Chrome : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) {
            progress = newProgress
        }

        // target="_blank" / window.open: la URL solo se conoce cuando la
        // ventana nueva empieza a navegar, así que se atrapa con un WebView
        // temporal y se enruta como cualquier otro enlace.
        override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
            val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
            val catcher = WebView(view.context)
            catcher.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(catcherView: WebView, request: WebResourceRequest): Boolean {
                    if (!route(request.url)) this@StoreWebView.view.loadUrl(request.url.toString())
                    catcherView.destroy()
                    return true
                }
            }
            transport.webView = catcher
            resultMsg.sendToTarget()
            return true
        }

        override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
            if (!isSite(Uri.parse(origin))) {
                callback.invoke(origin, false, false)
                return
            }
            host.requestPermissions(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            ) { granted -> callback.invoke(origin, granted, false) }
        }

        // Cámara para el escáner de códigos (getUserMedia).
        override fun onPermissionRequest(request: PermissionRequest) {
            val wantsCamera = PermissionRequest.RESOURCE_VIDEO_CAPTURE in request.resources
            if (!wantsCamera || !isSite(request.origin)) {
                request.deny()
                return
            }
            host.requestPermissions(arrayOf(Manifest.permission.CAMERA)) { granted ->
                if (granted) request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE)) else request.deny()
            }
        }

        override fun onShowFileChooser(
            webView: WebView,
            filePathCallback: ValueCallback<Array<Uri>>,
            fileChooserParams: FileChooserParams,
        ): Boolean {
            host.pickFiles(fileChooserParams.createIntent(), filePathCallback)
            return true
        }
    }

    /** Lo que el sitio puede pedirle a la app. Solo responde a páginas del sitio. */
    private inner class Bridge {
        @JavascriptInterface
        fun googleSignIn() {
            view.post { if (isSite(view.url?.let(Uri::parse))) host.signInWithGoogle() }
        }

        @JavascriptInterface
        fun share(title: String?, text: String?, url: String?) {
            view.post {
                if (!isSite(view.url?.let(Uri::parse))) return@post
                val body = listOfNotNull(text, url).filter { it.isNotBlank() }.joinToString("\n")
                if (body.isNotBlank()) host.shareText(title.orEmpty(), body)
            }
        }

        // --- Domicilios (ver utils/courierNative.ts en el sitio) ---

        @JavascriptInterface
        fun courierStart(token: String?, supabaseUrl: String?, anonKey: String?, language: String?) {
            val shift = ShiftConfig.of(token, supabaseUrl, anonKey, language) ?: return
            view.post { if (isSite(view.url?.let(Uri::parse))) host.startCourierShift(shift) }
        }

        @JavascriptInterface
        fun openSection(section: String?) {
            val target = Section.entries.firstOrNull { it.name.equals(section, ignoreCase = true) } ?: return
            view.post { host.openSection(target) }
        }

        @JavascriptInterface
        fun courierStop() {
            view.post { if (isSite(view.url?.let(Uri::parse))) host.stopCourierShift() }
        }

        @JavascriptInterface
        fun keepAwake(on: Boolean) {
            view.post { if (isSite(view.url?.let(Uri::parse))) host.keepScreenOn(on) }
        }

        @JavascriptInterface
        fun vibrate(pattern: String?) {
            view.post { if (isSite(view.url?.let(Uri::parse))) host.vibrate(pattern.orEmpty()) }
        }

        @JavascriptInterface
        fun notify(title: String?, body: String?) {
            val safeTitle = title.orEmpty().take(120)
            val safeBody = body.orEmpty().take(400)
            if (safeTitle.isBlank()) return
            view.post { if (isSite(view.url?.let(Uri::parse))) host.notify(safeTitle, safeBody) }
        }
    }

    private companion object {
        // Se ejecuta antes que el código del sitio: marca que corre dentro de
        // la app y le da navigator.share (no existe en un WebView) conectado
        // al menú de compartir de Android. Compartir archivos no se ofrece.
        const val PAGE_SCRIPT = """
            (function () {
              // Barra, menú y pie nativos en Negocios: con esta marca el sitio
              // oculta los suyos (pone .ios-native-chrome en <html>).
              window.Ventas365NativeChrome = true;
              if (window.__ventas365App) return;
              window.__ventas365App = true;
              if (!navigator.share) {
                navigator.share = function (data) {
                  data = data || {};
                  if (data.files && data.files.length) return Promise.reject(new Error('files not supported'));
                  Ventas365Android.share(data.title || '', data.text || '', data.url || '');
                  return Promise.resolve();
                };
                navigator.canShare = function (data) { return !(data && data.files && data.files.length); };
              }
            })();
        """
    }
}
