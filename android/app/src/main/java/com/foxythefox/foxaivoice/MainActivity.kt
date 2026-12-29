package com.foxythefox.foxaivoice

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.*
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import android.net.Uri
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var orb: OrbView
    private lateinit var input: EditText
    private lateinit var backend: EditText
    private lateinit var modelPicker: Spinner
    private lateinit var modelInfo: TextView
    private lateinit var packPicker: Spinner
    private lateinit var packInfo: TextView
    private val packsDir by lazy { File(filesDir, "packs").apply { mkdirs() } }
    private var packFiles: List<File> = emptyList()
    private val modelsDir by lazy { File(filesDir, "models").apply { mkdirs() } }
    private var modelFiles: List<File> = emptyList()
    @Volatile private var localAi: LocalAiEngine? = null
    private lateinit var conversation: TextView
    private lateinit var tts: TextToSpeech
    private val prefs by lazy { getSharedPreferences("foxai", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(5, 8, 19)
        window.navigationBarColor = Color.rgb(5, 8, 19)
        tts = TextToSpeech(this, this)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(18), dp(22), dp(20))
            setBackgroundColor(Color.rgb(5, 8, 19))
        }

        page.addView(TextView(this).apply {
            text = "✦  FOXAI"
            textSize = 14f
            letterSpacing = .22f
            setTextColor(Color.rgb(100, 226, 255))
            gravity = Gravity.CENTER
        }, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        page.addView(TextView(this).apply {
            text = "How can I help?"
            textSize = 29f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(9), 0, dp(2))
        }, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        page.addView(TextView(this).apply {
            text = "Your voice-powered AI assistant"
            textSize = 13f
            setTextColor(Color.rgb(145, 164, 190))
            gravity = Gravity.CENTER
        }, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        orb = OrbView(this)
        page.addView(orb, LinearLayout.LayoutParams(dp(220), dp(220)).apply {
            topMargin = dp(14)
            bottomMargin = dp(5)
        })

        status = TextView(this).apply {
            text = "Tap the orb or microphone to talk"
            textSize = 14f
            setTextColor(Color.rgb(190, 207, 229))
            gravity = Gravity.CENTER
        }
        page.addView(status, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        val mic = Button(this).apply {
            text = "🎙   Talk to FoxAI"
            textSize = 16f
            isAllCaps = false
            setTextColor(Color.rgb(3, 14, 28))
            background = rounded(Color.rgb(76, 222, 247), 26)
            setOnClickListener { startListening() }
        }
        page.addView(mic, LinearLayout.LayoutParams(matchParent(), dp(54)).apply {
            topMargin = dp(17)
        })
        orb.setOnClickListener { startListening() }

        conversation = TextView(this).apply {
            text = "FoxAI\nI'm ready when you are."
            textSize = 14f
            setTextColor(Color.rgb(225, 235, 248))
            setPadding(dp(16), dp(13), dp(16), dp(13))
            background = rounded(Color.rgb(17, 27, 46), 18)
        }
        page.addView(conversation, LinearLayout.LayoutParams(matchParent(), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(17)
        })

        input = EditText(this).apply {
            hint = "Message FoxAI…"
            setHintTextColor(Color.rgb(122, 144, 170))
            setTextColor(Color.WHITE)
            textSize = 15f
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_SEND
            setPadding(dp(16), 0, dp(16), 0)
            background = rounded(Color.rgb(20, 30, 49), 18)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_SEND) { sendMessage(text.toString()); true } else false
            }
        }
        page.addView(input, LinearLayout.LayoutParams(matchParent(), dp(52)).apply { topMargin = dp(12) })

        val send = Button(this).apply {
            text = "Send message"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(38, 101, 174), 18)
            setOnClickListener { sendMessage(input.text.toString()) }
        }
        page.addView(send, LinearLayout.LayoutParams(matchParent(), dp(47)).apply { topMargin = dp(8) })

        page.addView(TextView(this).apply {
            text = "ON-DEVICE AI MODELS"
            textSize = 11f
            letterSpacing = .16f
            setTextColor(Color.rgb(103, 205, 232))
            setPadding(dp(2), dp(20), 0, dp(7))
        }, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        modelInfo = TextView(this).apply {
            text = "Import a compatible model once. FoxAI can then generate replies offline."
            textSize = 12f
            setTextColor(Color.rgb(145, 164, 190))
            setPadding(dp(2), 0, dp(2), dp(8))
        }
        page.addView(modelInfo, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        modelPicker = Spinner(this).apply {
            background = rounded(Color.rgb(20, 30, 49), 12)
        }
        page.addView(modelPicker, LinearLayout.LayoutParams(matchParent(), dp(48)))

        page.addView(TextView(this).apply {
            text = "FOXAI MODEL EXTENSIONS (.FAP)"
            textSize = 11f
            letterSpacing = .16f
            setTextColor(Color.rgb(103, 205, 232))
            setPadding(dp(2), dp(17), 0, dp(7))
        }, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        packInfo = TextView(this).apply {
            text = "FAP packs add a specialist personality and instructions to your installed AI model."
            textSize = 12f
            setTextColor(Color.rgb(145, 164, 190))
            setPadding(dp(2), 0, dp(2), dp(8))
        }
        page.addView(packInfo, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        packPicker = Spinner(this).apply {
            background = rounded(Color.rgb(20, 30, 49), 12)
        }
        page.addView(packPicker, LinearLayout.LayoutParams(matchParent(), dp(48)))

        page.addView(Button(this).apply {
            text = "＋  Import .fap extension"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(38, 101, 174), 16)
            setOnClickListener { chooseFapFile() }
        }, LinearLayout.LayoutParams(matchParent(), dp(47)).apply { topMargin = dp(8) })

        page.addView(Button(this).apply {
            text = "＋  Import .litertlm model"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(38, 101, 174), 16)
            setOnClickListener { chooseModelFile() }
        }, LinearLayout.LayoutParams(matchParent(), dp(47)).apply { topMargin = dp(8) })

        page.addView(Button(this).apply {
            text = "✦  Open FoxAI Model Hub"
            isAllCaps = false
            setTextColor(Color.rgb(3, 14, 28))
            background = rounded(Color.rgb(76, 222, 247), 16)
            setOnClickListener { startActivity(Intent(this@MainActivity, ModelHubActivity::class.java)) }
        }, LinearLayout.LayoutParams(matchParent(), dp(49)).apply { topMargin = dp(8) })

        page.addView(Button(this).apply {
            text = "Get Gemma 3 270M (about 304 MB)"
            isAllCaps = false
            setTextColor(Color.rgb(100, 226, 255))
            background = rounded(Color.rgb(14, 25, 43), 14)
            setOnClickListener { openModelPage("https://huggingface.co/litert-community/gemma-3-270m-it/tree/main") }
        }, LinearLayout.LayoutParams(matchParent(), dp(44)).apply { topMargin = dp(8) })

        page.addView(Button(this).apply {
            text = "Get Gemma 3 1B (about 584 MB)"
            isAllCaps = false
            setTextColor(Color.rgb(100, 226, 255))
            background = rounded(Color.rgb(14, 25, 43), 14)
            setOnClickListener { openModelPage("https://huggingface.co/litert-community/Gemma3-1B-IT/tree/main") }
        }, LinearLayout.LayoutParams(matchParent(), dp(44)).apply { topMargin = dp(6) })

        page.addView(TextView(this).apply {
            text = "Download the .litertlm file in your browser, then import it here. Model pages may require a Hugging Face login and licence acceptance. Start with Gemma 3 270M on a 4 GB RAM phone."
            textSize = 11f
            setTextColor(Color.rgb(104, 124, 151))
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), 0)
        }, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        val settingsTitle = TextView(this).apply {
            text = "OPTIONAL CLOUD BACKEND"
            textSize = 11f
            letterSpacing = .16f
            setTextColor(Color.rgb(103, 205, 232))
            setPadding(dp(2), dp(18), 0, dp(7))
        }
        page.addView(settingsTitle, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        backend = EditText(this).apply {
            hint = "Your FoxAI HTTPS server URL"
            setHintTextColor(Color.rgb(110, 128, 150))
            setTextColor(Color.LTGRAY)
            textSize = 12f
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
            setText(prefs.getString("backend", ""))
            setPadding(dp(12), 0, dp(12), 0)
            background = rounded(Color.rgb(14, 21, 36), 12)
            setOnFocusChangeListener { _, hasFocus ->
                if (!hasFocus) prefs.edit().putString("backend", text.toString().trim()).apply()
            }
        }
        page.addView(backend, LinearLayout.LayoutParams(matchParent(), dp(45)))

        page.addView(TextView(this).apply {
            text = "You do not need this when a local model is installed. Cloud backend support is optional."
            textSize = 11f
            setTextColor(Color.rgb(104, 124, 151))
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(9), dp(4), 0)
        }, match(LinearLayout.LayoutParams.WRAP_CONTENT))

        refreshModelList()
        refreshFapList()
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            addView(page)
        })
    }

    override fun onResume() {
        super.onResume()
        if (::modelPicker.isInitialized) refreshModelList(prefs.getString("selected_model", null))
        if (::packPicker.isInitialized) refreshFapList(prefs.getString("selected_fap", null))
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
        } else if (requestCode == 43 && resultCode == RESULT_OK) {
            data?.data?.let { importModel(it) }
        } else if (requestCode == 44 && resultCode == RESULT_OK) {
            data?.data?.let { importFapPackage(it) }
        }
    }

    private fun chooseModelFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, 43)
    }

    private fun chooseFapFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, 44)
    }

    private fun importFapPackage(uri: Uri) {
        status.text = "Installing FAP extension…"
        thread {
            try {
                var displayName = "foxai-extension.fap"
                val cursor: Cursor? = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                cursor?.use { if (it.moveToFirst()) displayName = it.getString(0) ?: displayName }
                require(displayName.endsWith(".fap", ignoreCase = true)) {
                    "Choose a FoxAI .fap extension package."
                }
                val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val destination = File(packsDir, safeName)
                contentResolver.openInputStream(uri)?.use { source ->
                    FileOutputStream(destination).use { target -> source.copyTo(target) }
                } ?: throw IllegalStateException("Couldn't read the selected FAP file.")
                val pack = FapPackage.read(destination)
                runOnUiThread {
                    refreshFapList(destination.name)
                    packInfo.text = "${pack.name}: ${pack.description}"
                    status.text = "FAP extension installed."
                }
            } catch (error: Exception) {
                runOnUiThread { status.text = error.message ?: "FAP installation failed." }
            }
        }
    }

    private fun refreshFapList(selectName: String? = null) {
        packFiles = packsDir.listFiles { file -> file.isFile && file.name.endsWith(".fap", true) }
            ?.sortedBy { it.name.lowercase(Locale.ROOT) } ?: emptyList()
        val labels = listOf("Default FoxAI") + packFiles.map { file ->
            try { FapPackage.read(file).name } catch (_: Exception) { file.name + " (invalid)" }
        }
        packPicker.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        val wanted = selectName ?: prefs.getString("selected_fap", null)
        val selectedIndex = packFiles.indexOfFirst { it.name == wanted }.let { if (it >= 0) it + 1 else 0 }
        packPicker.setSelection(selectedIndex)
        packPicker.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                val selected = packFiles.getOrNull(position - 1)
                prefs.edit().putString("selected_fap", selected?.name).apply()
                if (selected == null) {
                    packInfo.text = "Default FoxAI assistant personality."
                } else {
                    try {
                        val pack = FapPackage.read(selected)
                        packInfo.text = "${pack.name}: ${pack.description}"
                    } catch (error: Exception) {
                        packInfo.text = error.message ?: "Invalid FAP package."
                    }
                }
                val currentModel = modelFiles.getOrNull(modelPicker.selectedItemPosition)
                if (currentModel != null && selected != null) loadLocalModel(currentModel)
                else if (currentModel != null && selected == null) loadLocalModel(currentModel)
            }
        }
    }

    private fun selectedFapPrompt(): String {
        val selected = packFiles.firstOrNull { it.name == prefs.getString("selected_fap", null) }
            ?: return LocalAiEngine.DEFAULT_SYSTEM_INSTRUCTION
        return FapPackage.read(selected).systemPrompt
    }

    private fun openModelPage(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            status.text = "Couldn't open the model page."
        }
    }

    private fun importModel(uri: Uri) {
        status.text = "Importing model…"
        thread {
            try {
                var displayName = "foxai-model.litertlm"
                val cursor: Cursor? = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                cursor?.use { if (it.moveToFirst()) displayName = it.getString(0) ?: displayName }
                if (!displayName.endsWith(".litertlm", ignoreCase = true)) {
                    throw IllegalArgumentException("Please choose a .litertlm model file.")
                }
                val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val destination = File(modelsDir, safeName)
                contentResolver.openInputStream(uri)?.use { source ->
                    FileOutputStream(destination).use { target -> source.copyTo(target) }
                } ?: throw IllegalStateException("Couldn't read the selected file.")
                runOnUiThread {
                    refreshModelList(destination.name)
                    status.text = "Model imported. Loading…"
                }
            } catch (error: Exception) {
                runOnUiThread { status.text = error.message ?: "Model import failed." }
            }
        }
    }

    private fun refreshModelList(selectName: String? = null) {
        modelFiles = modelsDir.listFiles { file -> file.isFile && file.name.endsWith(".litertlm", true) }
            ?.sortedBy { it.name.lowercase(Locale.ROOT) } ?: emptyList()
        val labels = if (modelFiles.isEmpty()) listOf("No models imported") else modelFiles.map { it.name }
        modelPicker.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        if (modelFiles.isEmpty()) {
            modelInfo.text = "No local model yet. Get one below, then import its .litertlm file."
            return
        }
        val wanted = selectName ?: prefs.getString("selected_model", null)
        val index = modelFiles.indexOfFirst { it.name == wanted }.let { if (it >= 0) it else 0 }
        modelPicker.setSelection(index)
        modelPicker.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                val selected = modelFiles.getOrNull(position) ?: return
                prefs.edit().putString("selected_model", selected.name).apply()
                loadLocalModel(selected)
            }
        }
        modelPicker.onItemSelectedListener?.onItemSelected(modelPicker, null, index, 0)
    }

    private fun loadLocalModel(file: File) {
        status.text = "Loading \${file.name}…"
        modelInfo.text = "Preparing the local model. First load can take several seconds."
        orb.mode = 2
        thread {
            try {
                val old = localAi
                localAi = null
                old?.close()
                val engine = LocalAiEngine(applicationContext)
                engine.load(file, selectedFapPrompt())
                localAi = engine
                runOnUiThread {
                    status.text = "FoxAI is ready — offline"
                    modelInfo.text = "Active model: \${file.name}. Replies are generated on this phone."
                    orb.mode = 0
                }
            } catch (error: Exception) {
                runOnUiThread {
                    status.text = "Couldn't load this model."
                    modelInfo.text = error.message ?: "Check that this is a compatible .litertlm file."
                    orb.mode = 0
                }
            }
        }
    }

    private fun sendMessage(message: String) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        input.setText("")
        val offline = localAi
        if (offline != null) {
            val activeFile = modelFiles.getOrNull(modelPicker.selectedItemPosition)
            val cost = DailyCredits.costFor(activeFile)
            if (!DailyCredits.spend(this, cost)) {
                status.text = "Daily credits used up"
                conversation.text = "FOXAI\nYou have used today's credits. They reset automatically tomorrow."
                return
            }
            modelInfo.text = "Daily credits remaining: ${DailyCredits.remaining(this)}"
            conversation.text = "YOU\n$clean\n\nFOXAI\nThinking on your device…"
            status.text = "FoxAI is thinking offline…"
            orb.mode = 2
            thread {
                try {
                    val reply = offline.generate(clean)
                    runOnUiThread {
                        status.text = "FoxAI is ready — offline"
                        conversation.text = "YOU\n$clean\n\nFOXAI\n$reply"
                        orb.mode = 3
                        speak(reply)
                    }
                } catch (error: Exception) {
                    runOnUiThread {
                        status.text = "Local model error"
                        conversation.text = "YOU\n$clean\n\nFOXAI\nCouldn't generate a response. Try selecting the model again."
                        modelInfo.text = error.message ?: "Unknown local inference error."
                        orb.mode = 0
                    }
                }
            }
            return
        }
        val endpoint = backend.text.toString().trim().ifBlank { prefs.getString("backend", "").orEmpty() }
        conversation.text = "YOU\n$clean\n\nFOXAI\nThinking…"
        if (endpoint.isBlank()) {
            status.text = "AI server not connected"
            conversation.text = "YOU\n$clean\n\nFOXAI\nImport a compatible .litertlm model above to generate answers offline, without an AI API."
            speak("Please connect your FoxAI server to enable AI answers.")
            return
        }
        val cloudCost = DailyCredits.costFor(null)
        if (!DailyCredits.spend(this, cloudCost)) {
            status.text = "Daily credits used up"
            conversation.text = "FOXAI\nYou have used today's credits. They reset automatically tomorrow."
            return
        }
        modelInfo.text = "Daily credits remaining: ${DailyCredits.remaining(this)}"
        status.text = "FoxAI is thinking…"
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
                connection.outputStream.use {
                    it.write(JSONObject().put("message", clean).toString().toByteArray(Charsets.UTF_8))
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                connection.disconnect()
                if (code !in 200..299) throw IllegalStateException("HTTP $code")
                val reply = JSONObject(body).optString("reply", "The server did not return a reply.")
                runOnUiThread {
                    status.text = "FoxAI"
                    conversation.text = "YOU\n$clean\n\nFOXAI\n$reply"
                    orb.mode = 3
                    speak(reply)
                }
            } catch (_: Exception) {
                runOnUiThread {
                    status.text = "Connection problem"
                    conversation.text = "YOU\n$clean\n\nFOXAI\nCouldn't reach the AI server. Check the HTTPS URL and try again."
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
        localAi?.close()
        localAi = null
        if (::tts.isInitialized) tts.shutdown()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun match(height: Int) = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height)
    private fun matchParent() = LinearLayout.LayoutParams.MATCH_PARENT
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    class OrbView(context: Context) : android.view.View(context) {
        var mode = 0
            set(value) { field = value; invalidate() }
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var phase = 0f
        private val animator = android.animation.ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 5200L
            repeatCount = android.animation.ValueAnimator.INFINITE
            interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
        }
        override fun onAttachedToWindow() { super.onAttachedToWindow(); animator.start() }
        override fun onDetachedFromWindow() { animator.cancel(); super.onDetachedFromWindow() }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val radius = minOf(width, height) * .34f
            val palette = when (mode) {
                1 -> intArrayOf(Color.WHITE, Color.CYAN, Color.BLUE, Color.TRANSPARENT)
                2 -> intArrayOf(Color.WHITE, Color.rgb(125, 115, 255), Color.MAGENTA, Color.TRANSPARENT)
                3 -> intArrayOf(Color.WHITE, Color.rgb(65, 245, 220), Color.rgb(70, 120, 255), Color.TRANSPARENT)
                else -> intArrayOf(Color.WHITE, Color.rgb(45, 220, 255), Color.rgb(65, 100, 245), Color.TRANSPARENT)
            }
            paint.style = Paint.Style.FILL
            paint.shader = RadialGradient(cx, cy, radius * 1.65f, palette, floatArrayOf(0f, .32f, .7f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, radius * 1.65f, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(5f)
            paint.strokeCap = Paint.Cap.ROUND
            paint.shader = SweepGradient(cx, cy, intArrayOf(Color.CYAN, Color.BLUE, Color.MAGENTA, Color.rgb(255, 75, 170), Color.CYAN), null)
            val ring = RectF(cx - radius * 1.28f, cy - radius * 1.28f, cx + radius * 1.28f, cy + radius * 1.28f)
            canvas.save()
            canvas.rotate(phase, cx, cy)
            canvas.drawArc(ring, 0f, 305f, false, paint)
            canvas.restore()
            paint.shader = null
            paint.strokeWidth = dp(1.4f)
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
