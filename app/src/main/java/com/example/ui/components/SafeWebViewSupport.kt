package com.example.ui.components

import android.os.Build
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Shared Chromium WebView lifecycle & renderer crash recovery helpers.
 * Returning `true` from [onRenderProcessGone] prevents Android from terminating the host app
 * when the Chromium renderer child process exits or crashes (`aw_browser_terminator.cc` code -1).
 */
open class SafeWebViewClient(
    private val onRendererGone: (didCrash: Boolean) -> Unit = {}
) : WebViewClient() {

    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
        val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            detail?.didCrash() == true
        } else {
            true
        }
        Log.w("SafeWebViewClient", "WebView renderer gone (didCrash=$didCrash). Recovering host cleanly.")
        safeDisposeWebView(view)
        onRendererGone(didCrash)
        return true
    }
}

fun WebView.configureSafeRendererPolicy() {
    setLayerType(View.LAYER_TYPE_HARDWARE, null)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        runCatching {
            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
        }
    }
}

fun safeDisposeWebView(webView: WebView?) {
    if (webView == null) return
    runCatching {
        webView.stopLoading()
        webView.onPause()
        webView.loadUrl("about:blank")
        webView.clearHistory()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.removeAllViews()
        webView.destroy()
    }
}
