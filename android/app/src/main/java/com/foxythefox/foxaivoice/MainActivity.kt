package com.foxythefox.foxaivoice

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.animation.ValueAnimator
import android.view.animation.LinearInterpolator
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var orb: OrbView
    private lateinit var input: EditText
    private lateinit var backend: EditText
    private lateinit var tts: TextToSpeech
    private val prefs by lazy { getSharedPreferences("foxai", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(7, 11, 22)
        window.navigationBarColor = Color.rgb(7, 11, 22)
        tts = TextToSpeech(this, this)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(28), dp(24), dp(18))
            setBackgroundColor(Color.rgb(7, 11, 22))
        }
        page.addView(TextView(this).apply {
            text = "FOXAI VOICE"
            textSize = 13f
            letterSpacing = 0.28f
            setTextColor(Color.rgb(102, 225, 247))
            gravity = Gravity.CENTER
        }, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        page.addView(TextView(this).apply {
            text = "Your AI assistant"
            textSize = 25f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(2))
        }, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        orb = OrbView(this)
        page.addView(orb, LinearLayout.LayoutParams(dp(230), dp(230)).apply {
            topMargin = dp(24)
            bottomMargin = dp(12)
        })

        status = TextView(this).apply {
            text = "Tap the button to speak"
            textSize = 15f
            setTextColor(Color.rgb(183, 199, 218))
            gravity = Gravity.CENTER
        }
        page.addView(status, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        val mic = Button(this).apply {
            text = "  🎙  Talk to FoxAI"
            textSize = 16f
            setTextColor(Color.rgb(4, 17, 29))
            background = rounded(Color.rgb(67, 220, 244), 28)
            setOnClickListener { startListening() }
        }
        page.addView(mic, LinearLayout.LayoutParams(matchParent(), dp(54)).apply {
            topMargin = dp(20)
        })

        input = EditText(this).apply {
            hint = "Ask FoxAI anything..."
            setHintTextColor(Color.rgb(128, 147, 169))
            setTextColor(Color.WHITE)
            textSize = 15f
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_SEND
            setPadding(dp(16), 0, dp(16), 0)
            background = rounded(Color.rgb(20, 29, 47), 18)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_SEND) { sendMessage(text.toString()); true } else false
            }
        }
        page.addView(input, LinearLayout.LayoutParams(matchParent(), dp(52)).apply {
            topMargin = dp(16)
        })

        val send = Button(this).apply {
            text = "Send"
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(39, 105, 166), 18)
            setOnClickListener { sendMessage(input.text.toString()) }
        }
        page.addView(send, LinearLayout.LayoutParams(matchParent(), dp(48)).apply { topMargin = dp(8) })

        backend = EditText(this).apply {
            hint = "Backend HTTPS URL (optional for now)"
            setHintTextColor(Color.rgb(110, 128, 150))
            setTextColor(Color.LTGRAY)
            textSize = 12f
            setSingleLine(true)
            setText(prefs.getString("backend", ""))
            setPadding(dp(12), 0, dp(12), 0)
            background = rounded(Color.rgb(14, 21, 36), 12)
            setOnFocusChangeListener { _, hasFocus ->
                if (!hasFocus) prefs.edit().putString("backend", text.toString().trim()).apply()
            }
        }
        page.addView(backend, LinearLayout.LayoutParams(matchParent(), dp(44)).apply { topMargin = dp(14) })

        page.addView(TextView(this).apply {
            text = "Early preview • Voice input uses your device's speech service"
            textSize = 11f
            setTextColor(Color.rgb(105, 125, 150))
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        }, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        setContentView(ScrollView(this).apply { isFillViewport = true; addView(page) })
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech recognition isn't available on this device."
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 41)
            return
        }
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to FoxAI")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            status.text = "Listening…"
            orb.mode = 1
            startActivityForResult(intent, 42)
        } catch (_: Exception) {
            status.text = "Couldn't start speech recognition."
            orb.mode = 0
        }
    }

    @Deprecated("Legacy activity result API keeps compatibility broad")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 42) {
            orb.mode = 0
            val spoken = if (resultCode == RESULT_OK) data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() else null
            if (!spoken.isNullOrBlank()) {
                input.setText(spoken)
                sendMessage(spoken)
            } else status.text = "Didn't catch that. Tap to try again."
        }
    }

    private fun sendMessage(message: String) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        input.setText("")
        val endpoint = backend.text.toString().trim().ifBlank { prefs.getString("backend", "").orEmpty() }
        if (endpoint.isBlank()) {
            status.text = "I heard you say: $clean"
            speak("I heard you say: $clean. Connect the FoxAI backend URL to enable AI answers.")
            return
        }
        status.text = "Thinking…"
        orb.mode = 2
        thread {
            try {
                val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15000
                    readTimeout = 30000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                connection.outputStream.use { it.write(JSONObject().put("message", clean).toString().toByteArray(Charsets.UTF_8)) }
                val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
                val body = stream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val reply = JSONObject(body).optString("reply", "The server did not return a reply.")
                runOnUiThread {
                    status.text = reply
                    orb.mode = 3
                    speak(reply)
                }
            } catch (_: Exception) {
                runOnUiThread {
                    status.text = "Couldn't reach the backend. Check the HTTPS URL and connection."
                    orb.mode = 0
                }
            }
        }
    }

    private fun speak(text: String) {
        if (::tts.isInitialized) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "foxai-reply")
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) tts.language = Locale.getDefault()
    }

    override fun onDestroy() {
        if (::tts.isInitialized) tts.shutdown()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun match(height: Int) = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height)
    private fun matchParent() = LinearLayout.LayoutParams.MATCH_PARENT
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }

    class OrbView(context: Context) : View(context) {
        var mode = 0
            set(value) { field = value; invalidate() }
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var phase = 0f
        private val glowAnimator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 5200L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            glowAnimator.start()
        }

        override fun onDetachedFromWindow() {
            glowAnimator.cancel()
            super.onDetachedFromWindow()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val radius = minOf(width, height) * 0.36f
            val colors = when (mode) {
                1 -> intArrayOf(Color.WHITE, Color.rgb(50, 225, 255), Color.rgb(45, 105, 255), Color.TRANSPARENT)
                2 -> intArrayOf(Color.WHITE, Color.rgb(100, 130, 255), Color.rgb(170, 75, 255), Color.TRANSPARENT)
                3 -> intArrayOf(Color.WHITE, Color.rgb(65, 245, 220), Color.rgb(70, 120, 255), Color.TRANSPARENT)
                else -> intArrayOf(Color.WHITE, Color.rgb(45, 220, 255), Color.rgb(65, 100, 245), Color.TRANSPARENT)
            }
            paint.shader = RadialGradient(cx, cy, radius * 1.45f, colors, floatArrayOf(0f, .34f, .72f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, radius * 1.45f, paint)
            paint.shader = null

            // Animated RGB halo, similar to the light sweep shown by voice assistants.
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(5f)
            paint.strokeCap = Paint.Cap.ROUND
            val ring = RectF(cx - radius * 1.25f, cy - radius * 1.25f, cx + radius * 1.25f, cy + radius * 1.25f)
            paint.shader = SweepGradient(cx, cy,
                intArrayOf(Color.CYAN, Color.BLUE, Color.MAGENTA, Color.rgb(255, 70, 160), Color.CYAN),
                null
            )
            canvas.save()
            canvas.rotate(phase, cx, cy)
            canvas.drawArc(ring, 0f, 300f, false, paint)
            canvas.restore()
            paint.shader = null

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(1.5f)
            paint.color = Color.argb(150, 110, 220, 255)
            canvas.drawCircle(cx, cy, radius * 1.12f, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(210, 255, 255, 255)
            canvas.drawCircle(cx - radius * .25f, cy - radius * .28f, radius * .10f, paint)
            paint.color = Color.argb(100, 130, 220, 255)
            canvas.drawCircle(cx + radius * .25f, cy + radius * .22f, radius * .12f, paint)
        }
        private fun dp(v: Float) = v * resources.displayMetrics.density
    }
}
