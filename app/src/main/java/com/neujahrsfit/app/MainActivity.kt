package com.neujahrsfit.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var webView: WebView
    private var lastBackPressTime: Long = 0
    private var tts: TextToSpeech? = null
    @Volatile
    private var isTtsReady: Boolean = false
    private var pendingExportJson: String? = null

    private val requestNotificationPerm =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Toast.makeText(
                    this,
                    "Hinweis: Benachrichtigungen sind in den Android-Einstellungen deaktiviert.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    private val createBackupLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val data = pendingExportJson
            pendingExportJson = null
            if (uri != null && data != null) {
                try {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(data.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(this, "Backup erfolgreich gespeichert!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this, "Fehler beim Speichern: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }

    private val openBackupLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                try {
                    val content = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    }
                    if (!content.isNullOrBlank()) {
                        val quoted = JSONObject.quote(content)
                        webView.post {
                            webView.evaluateJavascript("window.onNativeBackupImported($quoted)", null)
                        }
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "Fehler beim Laden: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        ReminderScheduler.ensureChannel(this)

        try {
            tts = TextToSpeech(this, this)
        } catch (_: Exception) {
            isTtsReady = false
        }

        webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#0F1117"))
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = true
                mediaPlaybackRequiresUserGesture = false
                cacheMode = WebSettings.LOAD_DEFAULT
                builtInZoomControls = false
                displayZoomControls = false
                setSupportZoom(false)
            }
            addJavascriptInterface(AndroidBridge(), "AndroidBridge")
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
        }

        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    val now = System.currentTimeMillis()
                    if (now - lastBackPressTime < 2000) {
                        finish()
                    } else {
                        lastBackPressTime = now
                        Toast.makeText(
                            this@MainActivity,
                            "Nochmal drücken zum Beenden",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        })
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale.GERMAN)
            isTtsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            tts?.setSpeechRate(1.02f)
        } else {
            isTtsReady = false
        }
    }

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    inner class AndroidBridge {

        @JavascriptInterface
        fun speak(text: String) {
            if (!isTtsReady || text.isBlank()) return
            runOnUiThread {
                try {
                    tts?.speak(
                        text,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "nf_${System.currentTimeMillis()}"
                    )
                } catch (_: Exception) {
                }
            }
        }

        @JavascriptInterface
        fun stopSpeech() {
            runOnUiThread {
                try {
                    tts?.stop()
                } catch (_: Exception) {
                }
            }
        }

        @JavascriptInterface
        fun isTtsAvailable(): Boolean = isTtsReady

        @JavascriptInterface
        fun scheduleReminders(enabled: Boolean, hour: Int, minute: Int, daysCsv: String) {
            runOnUiThread {
                if (enabled) ensureNotificationPermission()
                ReminderScheduler.saveAndSchedule(this@MainActivity, enabled, hour, minute, daysCsv)
                Toast.makeText(
                    this@MainActivity,
                    if (enabled) "Erinnerung gespeichert!" else "Erinnerungen deaktiviert",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        @JavascriptInterface
        fun sendTestNotification() {
            runOnUiThread {
                ensureNotificationPermission()
                ReminderScheduler.showNotification(
                    this@MainActivity,
                    "Neujahrs-Fit Test",
                    "Deine Trainings-Erinnerungen funktionieren einwandfrei!"
                )
            }
        }

        @JavascriptInterface
        fun exportBackupFile(jsonContent: String) {
            runOnUiThread {
                pendingExportJson = jsonContent
                val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                createBackupLauncher.launch("neujahrs-fit-backup-$stamp.json")
            }
        }

        @JavascriptInterface
        fun importBackupFile() {
            runOnUiThread {
                openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
        }

        @JavascriptInterface
        fun fetchRemoteJson(urlStr: String, token: String): String {
            return try {
                val url = URL(urlStr)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10000
                    readTimeout = 10000
                    useCaches = false
                    setRequestProperty("Accept", "application/json")
                    if (token.isNotBlank()) {
                        setRequestProperty("Authorization", "token ${token.trim()}")
                    }
                }
                val code = conn.responseCode
                if (code in 200..299) {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    JSONObject().apply {
                        put("ok", true)
                        put("status", code)
                        put("body", body)
                    }.toString()
                } else {
                    JSONObject().apply {
                        put("ok", false)
                        put("status", code)
                        put("error", "HTTP $code")
                    }.toString()
                }
            } catch (e: Exception) {
                JSONObject().apply {
                    put("ok", false)
                    put("status", 0)
                    put("error", e.message ?: "Netzwerkfehler")
                }.toString()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        webView.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
    }

    override fun onDestroy() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        webView.destroy()
        super.onDestroy()
    }
}
