package com.example.ocr

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject

class WebViewOcrEngine(
    context: Context,
    private val onProgress: (Int, String) -> Unit,
    private val onResult: (OcrResult) -> Unit,
    private val onError: (String) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isPageLoaded = false
    private var pendingScript: String? = null

    val webView: WebView = WebView(context).apply {
        @SuppressLint("SetJavaScriptEnabled")
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = false
            databaseEnabled = false
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        addJavascriptInterface(BridgeInterface(), "AndroidOcrBridge")
        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                isPageLoaded = true
                pendingScript?.let { script ->
                    pendingScript = null
                    view?.evaluateJavascript(script, null)
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) {
                    mainHandler.post {
                        onError("OCR engine initialization error: ${error?.description}")
                    }
                }
            }
        }
        val html = context.assets.open("ocr_bridge.html").bufferedReader().use { it.readText() }
        loadDataWithBaseURL(
            "https://appassets.androidplatform.net/",
            html,
            "text/html",
            "UTF-8",
            null,
        )
    }

    fun recognize(base64DataUrl: String, language: OcrLanguage) {
        val escapedUrl = JSONObject.quote(base64DataUrl)
        val escapedLang = JSONObject.quote(language.tesseractCode)
        val script = "window.runLocalOcr($escapedUrl, $escapedLang);"
        mainHandler.post {
            onProgress(2, "Preparing local Tesseract.js OCR...")
            if (isPageLoaded) {
                webView.evaluateJavascript(script, null)
            } else {
                pendingScript = script
            }
        }
    }

    fun clearMemory() {
        mainHandler.post {
            if (isPageLoaded) {
                webView.evaluateJavascript("window.clearOcrMemory();", null)
            }
        }
    }

    fun destroy() {
        mainHandler.post {
            webView.removeJavascriptInterface("AndroidOcrBridge")
            webView.destroy()
        }
    }

    private inner class BridgeInterface {
        @JavascriptInterface
        fun onProgress(percent: Int, status: String) {
            mainHandler.post {
                onProgress.invoke(percent.coerceIn(0, 100), status)
            }
        }

        @JavascriptInterface
        fun onResult(jsonPayload: String) {
            mainHandler.post {
                try {
                    val obj = JSONObject(jsonPayload)
                    val rawText = obj.optString("rawText", "")
                    val meanConf = obj.optDouble("meanConfidence", 0.0).toFloat()
                    val arr = obj.optJSONArray("lines")
                    val lines = mutableListOf<OcrLine>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.optJSONObject(i) ?: continue
                            val text = item.optString("text", "").trim()
                            val conf = item.optDouble("confidence", meanConf.toDouble()).toFloat()
                            if (text.isNotEmpty()) {
                                lines.add(OcrLine(text = text, confidence = conf))
                            }
                        }
                    }
                    onResult.invoke(OcrResult(rawText = rawText, meanConfidence = meanConf, lines = lines))
                } catch (e: Exception) {
                    onError.invoke("Failed to parse OCR output: ${e.message}")
                }
            }
        }

        @JavascriptInterface
        fun onError(message: String) {
            mainHandler.post {
                onError.invoke(message)
            }
        }
    }
}
