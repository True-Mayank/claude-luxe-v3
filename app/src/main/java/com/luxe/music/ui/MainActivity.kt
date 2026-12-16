package com.luxe.music.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.webkit.WebChromeClient
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.webkit.WebViewAssetLoader
import com.luxe.music.R
import com.luxe.music.player.LuxeMediaController
import com.luxe.music.ui.theme.ThemeManager
import com.luxe.music.util.CoroutineScopes
import com.luxe.music.util.Logger
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var mediaController: LuxeMediaController

    @Inject
    lateinit var themeManager: ThemeManager

    private lateinit var webView: WebView
    private lateinit var webViewAssetLoader: WebViewAssetLoader
    private var nativeFolderUri: Uri? = null
    private var hasWritePermission = false

    // Activity Result Launchers
    private val pickFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let { handleFolderSelected(it) }
    }

    private val requestWritePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let { handleWritePermissionResult(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Apply theme after super.onCreate so themeManager is initialized
        themeManager.applyTheme(this)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        setupWebView()
        setupBackPress()
        setupIntentHandlers()

        // Restore folder permission
        restoreFolderPermission()

        // Initialize visualizer connection
        // setupVisualizerBridge()
    }

    private fun enableEdgeToEdge() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
    }

    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
    private fun setupWebView() {
        webViewAssetLoader = WebViewAssetLoaderConfig.create(this)

        val settings = webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            allowContentAccess = false
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            textZoom = 100
            loadWithOverviewMode = false
            useWideViewPort = false
            cacheMode = WebSettings.LOAD_DEFAULT
            databasePath = cacheDir.absolutePath
        }

        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView?, url: String?): WebResourceResponse? {
                return webViewAssetLoader.shouldInterceptRequest(Uri.parse(url ?: "")) ?:
                    super.shouldInterceptRequest(view, url)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectJavaScriptBridge()
                notifyPageReady()
            }

            override fun onReceivedError(view: WebView?, request: android.webkit.WebResourceRequest?, error: android.webkit.WebResourceError?) {
                super.onReceivedError(view, request, error)
                Logger.e("WebView error: ${error?.description}")
            }
        }

        webView.addJavascriptInterface(JavaScriptBridge(this, mediaController, lifecycleScope), "LuxeAndroid")
        webView.loadUrl("https://luxe.local/assets/index.html")
    }

    private fun injectJavaScriptBridge() {
        // Inject bridge initialization script
        val script = """
            (function() {
                window.LuxeAndroid = window.LuxeAndroid || {};
                window.LuxeAndroid.isNative = true;
                window.dispatchEvent(new Event('luxe:native-ready'));
            })();
        """
        webView.evaluateJavascript(script, null)
    }

    private fun notifyPageReady() {
        // Send initial state to WebView
        lifecycleScope.launch {
            mediaController.playbackState.collect { state ->
                sendPlaybackStateToWeb(state)
            }
        }
    }

    private fun sendPlaybackStateToWeb(state: com.luxe.music.data.model.PlaybackState) {
        val script = "window.LuxeAndroidNativeState && window.LuxeAndroidNativeState(${state.toJson()});"
        webView.evaluateJavascript(script, null)
    }

    private fun setupBackPress() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val handled = webView.evaluateJavascript(
                    "(function(){try{return !!(window.LuxeBack&&window.LuxeBack());}catch(e){return false;}})()",
                    null
                )
                // WebView.evaluateJavascript is async, so we need a different approach
                // Use runJavaScript and handle in JavaScript
                webView.evaluateJavascript("window.LuxeBack ? window.LuxeBack() : false") { result ->
                    if (result != "true") {
                        moveTaskToBack(true)
                    }
                }
            }
        })
    }

    private fun setupIntentHandlers() {
        intent?.let { handleIntent(it) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                intent.data?.let { uri ->
                    if ("luxe.local".equals(uri.host, ignoreCase = true)) {
                        // Deep link handling
                    }
                }
            }
            "android.media.action.MEDIA_PLAY_FROM_SEARCH" -> {
                // Voice command play
            }
        }
    }

    private fun restoreFolderPermission() {
        // Restore SAF permission from DataStore
    }

    private fun handleFolderSelected(uri: Uri) {
        val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
            Intent.FLAG_GRANT_PREFIX_URI_PERMISSION

        try {
            contentResolver.takePersistableUriPermission(uri, takeFlags)
            nativeFolderUri = uri
            hasWritePermission = checkWritePermission(uri)

            // Notify WebView
            val script = "window.LUXEAndroid && window.LUXEAndroid.onFolderSelected('${uri.toString()}');"
            webView.evaluateJavascript(script, null)

            // Save to DataStore
        } catch (e: SecurityException) {
            Logger.w("Failed to persist folder permission", e)
        }
    }

    private fun checkWritePermission(uri: Uri): Boolean {
        val permissions = contentResolver.persistedUriPermissions
        return permissions.any { it.uri.toString() == uri.toString() && it.isWritePermission }
    }

    private fun handleWritePermissionResult(uri: Uri) {
        val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION

        try {
            contentResolver.takePersistableUriPermission(uri, takeFlags)
            hasWritePermission = checkWritePermission(uri)
        } catch (e: Exception) {
            Logger.w("Failed to get write permission", e)
        }
    }

    fun requestFolderPick() {
        pickFolderLauncher.launch(null)
    }

    fun requestWritePermission() {
        nativeFolderUri?.let { uri ->
            requestWritePermissionLauncher.launch(uri)
        }
    }

    fun hasWritePermission(): Boolean = hasWritePermission

    fun getNativeFolderUri(): Uri? = nativeFolderUri

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Handle audio permission for visualizer
    }
}