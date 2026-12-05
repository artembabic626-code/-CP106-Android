package com.cp106.routercontrol

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebView
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat

class MainActivity : Activity() {
    private lateinit var webView: WebView

    private val assetLoader by lazy {
        WebViewAssetLoader.Builder()
            .addPathHandler(
                "/assets/",
                WebViewAssetLoader.AssetsPathHandler(this)
            )
            .build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WebView.setWebContentsDebuggingEnabled(false)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.allowFileAccessFromFileURLs = false
            settings.allowUniversalAccessFromFileURLs = false
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                settings.safeBrowsingEnabled = true
            }

            webViewClient = object : WebViewClientCompat() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ) = assetLoader.shouldInterceptRequest(request.url)

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    if (!request.isForMainFrame) return false
                    return handleNavigation(request.url)
                }

                @Suppress("DEPRECATION")
                override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                    return handleNavigation(Uri.parse(url))
                }
            }
        }

        setContentView(webView)
        webView.loadUrl("https://appassets.androidplatform.net/assets/index.html")
    }

    private fun handleNavigation(uri: Uri): Boolean {
        val isLocalAppAsset =
            uri.scheme == "https" &&
            uri.host == "appassets.androidplatform.net" &&
            uri.encodedPath?.startsWith("/assets/") == true

        if (isLocalAppAsset) return false

        val host = uri.host?.lowercase().orEmpty()
        val isYandexDomain =
            host == "yandex.ru" || host.endsWith(".yandex.ru") ||
            host == "yandex.com" || host.endsWith(".yandex.com") ||
            host == "ya.ru" || host.endsWith(".ya.ru") ||
            host == "yandex.net" || host.endsWith(".yandex.net")

        val isYandexPage =
            uri.scheme == "https" &&
            isYandexDomain &&
            (uri.port == -1 || uri.port == 443) &&
            uri.encodedUserInfo == null

        if (isYandexPage) return false

        val isRouterPanel =
            uri.scheme == "http" &&
            uri.host == "192.168.0.1" &&
            (uri.port == -1 || uri.port == 80) &&
            uri.encodedUserInfo == null

        if (isRouterPanel) {
            return try {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
                true
            } catch (_: ActivityNotFoundException) {
                true
            }
        }

        // All other top-level navigation is blocked.
        return true
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.webViewClient = android.webkit.WebViewClient()
            webView.removeAllViews()
            webView.destroy()
        }
        super.onDestroy()
    }
}
