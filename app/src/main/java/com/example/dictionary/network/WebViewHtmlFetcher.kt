package com.example.dictionary.network

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONTokener
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class WebViewHtmlFetcher(
    private val context: Context
) {

    suspend fun fetchHtml(url: String): String =
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { continuation ->

                val handler = Handler(Looper.getMainLooper())
                val webView = WebView(context)

                var finished = false
                val timeoutMs = 60_000L

                fun cleanup() {
                    handler.removeCallbacksAndMessages(null)
                    webView.stopLoading()
                    webView.webViewClient = WebViewClient()
                    webView.destroy()
                }

                fun succeed(html: String) {
                    if (finished) return
                    finished = true

                    continuation.resume(html)
                    cleanup()
                }

                fun fail(error: Throwable) {
                    if (finished) return
                    finished = true

                    continuation.resumeWithException(error)
                    cleanup()
                }

                val timeout = Runnable {
                    fail(
                        IOException(
                            "Timed out waiting for browser verification"
                        )
                    )
                }

                val poll = object : Runnable {
                    override fun run() {
                        if (finished) return

                        webView.evaluateJavascript(
                            """
                            (function() {
                                const title =
                                    document.title.toLowerCase();

                                const text =
                                    document.body?.innerText || "";

                                const challenge =
                                    title.includes("just a moment") ||
                                    text.includes("Verify you are human") ||
                                    document.querySelector(
                                        "#challenge-form, " +
                                        "iframe[src*='challenges.cloudflare.com']"
                                    ) !== null;

                                if (challenge) return null;

                                if (document.readyState !== "complete") {
                                    return null;
                                }

                                if (!document.body || !text.trim()) {
                                    return null;
                                }

                                return document.documentElement.outerHTML;
                            })();
                            """.trimIndent()
                        ) { result ->

                            if (finished) return@evaluateJavascript

                            val html = runCatching {
                                JSONTokener(result).nextValue() as? String
                            }.getOrNull()

                            if (!html.isNullOrBlank()) {
                                succeed(html)
                            } else {
                                handler.postDelayed(this, 500)
                            }
                        }
                    }
                }

                continuation.invokeOnCancellation {
                    handler.post {
                        if (!finished) {
                            finished = true
                            cleanup()
                        }
                    }
                }

                CookieManager.getInstance().setAcceptCookie(true)

                webView.settings.userAgentString = OKHttpWebClient.USER_AGENT
                webView.settings.javaScriptEnabled = true
                webView.settings.domStorageEnabled = true

                webView.webViewClient = object : WebViewClient() {

                    override fun onPageFinished(
                        view: WebView,
                        finishedUrl: String
                    ) {
                        super.onPageFinished(view, finishedUrl)

                        if (!finished) {
                            handler.removeCallbacks(poll)
                            handler.post(poll)
                        }
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest
                    ): Boolean {
                        return false
                    }
                }

                handler.postDelayed(timeout, timeoutMs)
                webView.loadUrl(url)
            }
        }
}