package com.repostaje.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.graphics.BitmapFactory
import android.provider.MediaStore
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import androidx.webkit.WebViewAssetLoader
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.json.JSONObject
import java.io.File

class MainActivity : Activity() {

    private lateinit var web: WebView
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var photoUri: Uri? = null

    private val appHost = "appassets.androidplatform.net"
    private val startUrl = "https://$appHost/assets/index.html"
    private val pickRequest = 42

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Sirve la página desde los assets con un origen https real,
        // así localStorage y las llamadas a la API funcionan como en un navegador.
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        web = WebView(this)
        setContentView(web)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = true
            setSupportMultipleWindows(false)
        }

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)

            // Cualquier enlace externo (el Google Form) se abre fuera de la app:
            // en el navegador o en la app de Google, con tu sesión iniciada.
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url
                if (url.host == appHost) return false
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, url))
                } catch (_: ActivityNotFoundException) { }
                return true
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView,
                callback: ValueCallback<Array<Uri>>,
                params: FileChooserParams
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                openPicker()
                return true
            }
        }

        web.addJavascriptInterface(OcrBridge(), "AndroidOCR")

        if (savedInstanceState != null) web.restoreState(savedInstanceState) else web.loadUrl(startUrl)
    }

    /** Ofrece hacer la foto con la cámara o elegirla de la galería. */
    private fun openPicker() {
        val gallery = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }

        val extras = mutableListOf<Intent>()
        try {
            val dir = File(cacheDir, "fotos").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "ticket_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            photoUri = uri
            val camera = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, uri)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (camera.resolveActivity(packageManager) != null) extras.add(camera)
        } catch (_: Exception) {
            photoUri = null
        }

        val chooser = Intent.createChooser(gallery, "Foto del ticket").apply {
            putExtra(Intent.EXTRA_INITIAL_INTENTS, extras.toTypedArray())
        }
        try {
            startActivityForResult(chooser, pickRequest)
        } catch (_: ActivityNotFoundException) {
            fileCallback?.onReceiveValue(null)
            fileCallback = null
        }
    }

    @Deprecated("Activity API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickRequest) return
        val cb = fileCallback ?: return
        fileCallback = null

        if (resultCode != RESULT_OK) {
            cb.onReceiveValue(null)
            return
        }
        val picked = data?.data
        val result: Array<Uri>? = when {
            picked != null -> arrayOf(picked)
            photoUri != null && (File(cacheDir, "fotos").listFiles()?.any { it.length() > 0 } == true) -> arrayOf(photoUri!!)
            else -> null
        }
        cb.onReceiveValue(result)
    }

    /** Lee el texto de la foto con ML Kit y lo devuelve a la página. */
    inner class OcrBridge {
        private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        @JavascriptInterface
        fun recognize(id: String, base64: String) {
            try {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp == null) { reply(id, null, "imagen"); return }
                recognizer.process(InputImage.fromBitmap(bmp, 0))
                    .addOnSuccessListener { reply(id, it.text, null) }
                    .addOnFailureListener { reply(id, null, "ocr") }
            } catch (e: Exception) {
                reply(id, null, "ocr")
            }
        }

        private fun reply(id: String, text: String?, err: String?) {
            val js = "window.__ocrDone(${JSONObject.quote(id)}, ${JSONObject.quote(text ?: "")}, ${if (err == null) "null" else JSONObject.quote(err)})"
            runOnUiThread { web.evaluateJavascript(js, null) }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    @Deprecated("Activity API")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
