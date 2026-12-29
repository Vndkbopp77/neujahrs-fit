package com.neujahrsfit.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioAttributes
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.view.View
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
import org.json.JSONArray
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
    private var selectedVoiceName: String = ""
    private var voiceRate: Float = 0.95f
    private var voicePitch: Float = 0.98f
    private var triedGoogleTts: Boolean = true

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
                    Toast.makeText(this, "Backup gespeichert.", Toast.LENGTH_SHORT).show()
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

        val prefs = getSharedPreferences(ReminderScheduler.PREFS_NAME, Context.MODE_PRIVATE)
        selectedVoiceName = prefs.getString("tts_voice", "") ?: ""
        voiceRate = prefs.getFloat("tts_rate", 0.95f)
        voicePitch = prefs.getFloat("tts_pitch", 0.98f)

        try {
            tts = TextToSpeech(this, this, "com.google.android.tts")
        } catch (_: Exception) {
            triedGoogleTts = false
            try {
                tts = TextToSpeech(this, this)
            } catch (_: Exception) {
                isTtsReady = false
            }
        }

        webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#101412"))
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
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

    private fun scoreGermanVoice(v: Voice): Int {
        var score = v.quality
        val n = v.name.lowercase(Locale.US)
        if (v.locale?.country.equals("DE", ignoreCase = true)) score += 60
        if (n.contains("neural") || n.contains("wavenet") || n.contains("natural")) score += 220
        if (v.isNetworkConnectionRequired || n.contains("network")) score += 110
        if (n.contains("nfh") || n.contains("gba") || n.contains("sfg") || n.contains("deg")) score += 55
        if (n.contains("legacy") || n.contains("compact") || n.contains("pico") || n.contains("espeak")) score -= 250
        return score
    }

    private fun getSortedGermanVoices(): List<Voice> {
        val all = try { tts?.voices } catch (_: Exception) { null } ?: return emptyList()
        return all.filter { v ->
            v.locale?.language?.equals("de", ignoreCase = true) == true &&
                !(v.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) ?: false)
        }.sortedByDescending { scoreGermanVoice(it) }
    }

    private fun applyVoiceConfig() {
        val engine = tts ?: return
        try {
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
        } catch (_: Exception) {
        }

        val voices = getSortedGermanVoices()
        val chosen = if (selectedVoiceName.isNotBlank()) {
            voices.firstOrNull { it.name == selectedVoiceName } ?: voices.firstOrNull()
        } else {
            voices.firstOrNull()
        }

        if (chosen != null) {
            try {
                engine.voice = chosen
                selectedVoiceName = chosen.name
            } catch (_: Exception) {
                engine.setLanguage(Locale.GERMANY)
            }
        } else {
            engine.setLanguage(Locale.GERMANY)
        }

        engine.setSpeechRate(voiceRate.coerceIn(0.75f, 1.25f))
        engine.setPitch(voicePitch.coerceIn(0.80f, 1.20f))
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale.GERMANY)
            isTtsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            if (isTtsReady) {
                applyVoiceConfig()
                if (::webView.isInitialized) {
                    webView.post {
                        webView.evaluateJavascript(
                            "window.onNativeVoicesReady && window.onNativeVoicesReady()",
                            null
                        )
                    }
                }
            }
        } else if (triedGoogleTts) {
            triedGoogleTts = false
            try {
                tts?.shutdown()
                tts = TextToSpeech(this, this)
            } catch (_: Exception) {
                isTtsReady = false
            }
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

    private fun doHttpGetJson(urlStr: String, token: String): String {
        return try {
            val url = URL(urlStr)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 12000
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "NeujahrsFit/0.9.0 (Android; OpenSource)")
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

    inner class AndroidBridge {

        @JavascriptInterface
        fun speak(text: String) {
            if (!isTtsReady || text.isBlank()) return
            runOnUiThread {
                try {
                    val params = Bundle().apply {
                        putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                    }
                    tts?.speak(
                        text,
                        TextToSpeech.QUEUE_FLUSH,
                        params,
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
        fun setSystemBarColors(statusHex: String, navHex: String) {
            runOnUiThread {
                try {
                    val sCol = Color.parseColor(statusHex)
                    val nCol = Color.parseColor(navHex)
                    window.statusBarColor = sCol
                    window.navigationBarColor = nCol
                    webView.setBackgroundColor(sCol)
                } catch (_: Exception) {
                }
            }
        }

        @JavascriptInterface
        fun getGermanVoices(): String {
            val arr = JSONArray()
            val voices = getSortedGermanVoices()
            voices.take(12).forEachIndexed { idx, v ->
                val nLow = v.name.lowercase(Locale.US)
                val tag = when {
                    nLow.contains("neural") || nLow.contains("wavenet") -> "HD Neural"
                    v.isNetworkConnectionRequired || nLow.contains("network") -> "HD Online"
                    v.quality >= Voice.QUALITY_VERY_HIGH -> "Sehr hoch"
                    v.quality >= Voice.QUALITY_HIGH -> "Hoch"
                    else -> "Standard"
                }
                val shortCode = v.name.substringAfterLast("-x-", v.name.takeLast(8))
                    .replace("-network", "")
                    .replace("-local", "")
                    .uppercase(Locale.US)
                val label = "Stimme ${idx + 1} ($shortCode · $tag)"
                arr.put(JSONObject().apply {
                    put("name", v.name)
                    put("label", label)
                    put("quality", v.quality)
                    put("isNetwork", v.isNetworkConnectionRequired)
                    put("selected", v.name == selectedVoiceName)
                })
            }
            return JSONObject().apply {
                put("voices", arr)
                put("selected", selectedVoiceName)
                put("rate", voiceRate.toDouble())
                put("pitch", voicePitch.toDouble())
            }.toString()
        }

        @JavascriptInterface
        fun setVoiceSettings(voiceName: String, rate: Float, pitch: Float) {
            runOnUiThread {
                selectedVoiceName = voiceName
                voiceRate = rate.coerceIn(0.75f, 1.25f)
                voicePitch = pitch.coerceIn(0.80f, 1.20f)
                getSharedPreferences(ReminderScheduler.PREFS_NAME, Context.MODE_PRIVATE).edit()
                    .putString("tts_voice", selectedVoiceName)
                    .putFloat("tts_rate", voiceRate)
                    .putFloat("tts_pitch", voicePitch)
                    .apply()
                applyVoiceConfig()
            }
        }

        @JavascriptInterface
        fun openSystemTtsSettings() {
            runOnUiThread {
                try {
                    val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    startActivity(intent)
                } catch (_: Exception) {
                    try {
                        val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        startActivity(installIntent)
                    } catch (_: Exception) {
                        Toast.makeText(
                            this@MainActivity,
                            "Android-Einstellungen -> Bedienungshilfen -> Sprachausgabe öffnen",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

        @JavascriptInterface
        fun scheduleReminders(enabled: Boolean, hour: Int, minute: Int, daysCsv: String) {
            runOnUiThread {
                if (enabled) ensureNotificationPermission()
                ReminderScheduler.saveAndSchedule(this@MainActivity, enabled, hour, minute, daysCsv)
            }
        }

        @JavascriptInterface
        fun sendTestNotification() {
            runOnUiThread {
                ensureNotificationPermission()
                ReminderScheduler.showNotification(
                    this@MainActivity,
                    "Neujahrs-Fit",
                    "Deine Trainings-Erinnerung funktioniert."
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
        fun fetchRemoteJsonAsync(urlStr: String, token: String, reqId: String) {
            Thread {
                val res = doHttpGetJson(urlStr, token)
                val quotedId = JSONObject.quote(reqId)
                val quotedRes = JSONObject.quote(res)
                runOnUiThread {
                    if (::webView.isInitialized) {
                        webView.evaluateJavascript(
                            "window.onNativeJsonResult && window.onNativeJsonResult($quotedId, $quotedRes)",
                            null
                        )
                    }
                }
            }.start()
        }

        @JavascriptInterface
        fun fetchRemoteJson(urlStr: String, token: String): String {
            return doHttpGetJson(urlStr, token)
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
