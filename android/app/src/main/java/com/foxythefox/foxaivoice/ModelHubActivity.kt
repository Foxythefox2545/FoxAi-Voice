package com.foxythefox.foxaivoice

import android.app.Activity
import android.app.AlertDialog
import android.app.ProgressDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.concurrent.thread

class ModelHubActivity : Activity() {
    private lateinit var query: EditText
    private lateinit var status: TextView
    private lateinit var credits: TextView
    private lateinit var results: LinearLayout
    private val modelsDir by lazy { File(filesDir, "models").apply { mkdirs() } }
    private val packsDir by lazy { File(filesDir, "packs").apply { mkdirs() } }

    private data class ModelRepo(
        val id: String,
        val likes: Int,
        val downloads: Int,
        val files: List<ModelFile>,
        val sourceUrl: String? = null
    )

    private data class ModelFile(
        val name: String,
        val size: Long,
        val downloadUrl: String? = null
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(5, 8, 19)
        window.navigationBarColor = Color.rgb(5, 8, 19)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(22))
            setBackgroundColor(Color.rgb(5, 8, 19))
        }
        page.addView(label("FOXAI MODEL HUB", 22f, Color.rgb(100, 226, 255)))
        page.addView(label("Find compatible LiteRT-LM models online, download them, or create your own FoxAI assistant profile.", 13f, Color.LTGRAY))
        credits = label("", 14f, Color.rgb(100, 226, 255))
        page.addView(credits)
        updateCredits()

        query = EditText(this).apply {
            hint = "Search models (e.g. qwen, gemma, smollm)"
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 14f
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(12), 0, dp(12), 0)
            background = rounded(Color.rgb(20, 30, 49), 14)
        }
        page.addView(query, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(14) })

        page.addView(Button(this).apply {
            text = "Search online model catalogue"
            isAllCaps = false
            setOnClickListener { searchModels(query.text.toString().trim()) }
        }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(8) })

        page.addView(Button(this).apply {
            text = "Browse FoxAI hosted models"
            isAllCaps = false
            setOnClickListener { searchFoxAiModels() }
        }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(8) })

        page.addView(Button(this).apply {
            text = "＋  Create a model profile (.fap)"
            isAllCaps = false
            setOnClickListener { showModelMaker() }
        }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(8) })

        page.addView(Button(this).apply {
            text = "Browse Google's LiteRT model recipes"
            isAllCaps = false
            setOnClickListener { openUrl("https://github.com/google-ai-edge/litert-samples/tree/main/models") }
        }, LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(8) })

        status = label("Search the public Hugging Face model catalogue. Only repositories containing .litertlm files are shown.", 12f, Color.rgb(145, 164, 190))
        page.addView(status)
        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.addView(results)

        page.addView(label("Model compatibility", 15f, Color.rgb(100, 226, 255)))
        page.addView(label("FoxAI filters for .litertlm files. A file being listed does not guarantee it runs on every phone. On your 4 GB RAM Galaxy A07, start with the smallest model and leave memory for Android.", 12f, Color.rgb(145, 164, 190)))
        page.addView(label("Gated downloads can return HTTP 403. FoxAI will explain when you need to accept the model's terms on its host page. It does not collect your account password or access token.", 12f, Color.rgb(145, 164, 190)))

        setContentView(ScrollView(this).apply {
            isFillViewport = true
            addView(page)
        })
        searchModels("litert-community")
    }

    private fun searchModels(term: String) {
        if (term.isBlank()) {
            status.text = "Enter a model name or search term."
            return
        }
        status.text = "Searching online…"
        results.removeAllViews()
        thread {
            try {
                val encoded = URLEncoder.encode(term, "UTF-8")
                val url = URL("https://huggingface.co/api/models?search=$encoded&limit=50&full=true&sort=downloads&direction=-1")
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 25000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "FoxAI-Voice-Model-Finder")
                }
                val code = connection.responseCode
                if (code !in 200..299) throw IllegalStateException("Catalogue returned HTTP $code")
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val array = JSONArray(body)
                val found = ArrayList<ModelRepo>()
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val id = item.optString("modelId").ifBlank { item.optString("id") }
                    if (id.isBlank()) continue
                    val siblings = item.optJSONArray("siblings") ?: JSONArray()
                    val files = ArrayList<ModelFile>()
                    for (j in 0 until siblings.length()) {
                        val sibling = siblings.optJSONObject(j) ?: continue
                        val name = sibling.optString("rfilename")
                        if (name.endsWith(".litertlm", true)) {
                            files.add(ModelFile(name, sibling.optLong("size", 0L)))
                        }
                    }
                    if (files.isNotEmpty()) {
                        found.add(ModelRepo(id, item.optInt("likes"), item.optInt("downloads"), files))
                    }
                }
                runOnUiThread {
                    results.removeAllViews()
                    if (found.isEmpty()) {
                        status.text = "No public .litertlm files found for '$term'. Try a model family name or browse Google's recipes."
                    } else {
                        status.text = "Found ${found.size} model repositories with .litertlm files."
                        found.forEach { addRepoCard(it) }
                    }
                }
            } catch (error: Exception) {
                runOnUiThread { status.text = "Search failed: ${error.message ?: "network error"}" }
            }
        }
    }

    private fun searchFoxAiModels() {
        status.text = "Checking FoxAI's model releases…"
        results.removeAllViews()
        thread {
            try {
                val connection = (URL("https://api.github.com/repos/Foxythefox2545/FoxAi-Voice/releases/latest").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 25000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "FoxAI-Voice-Model-Hub")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                }
                val code = connection.responseCode
                if (code == 404) throw IllegalStateException("No FoxAI model release has been published yet. Run the 'Convert and publish FoxAI LiteRT-LM model' workflow first.")
                if (code !in 200..299) throw IllegalStateException("GitHub catalogue returned HTTP $code")
                val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                connection.disconnect()
                val assets = release.optJSONArray("assets") ?: JSONArray()
                val files = ArrayList<ModelFile>()
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val url = asset.optString("browser_download_url")
                    if (name.endsWith(".litertlm", true) && url.startsWith("https://")) {
                        files.add(ModelFile(name, asset.optLong("size", 0L), url))
                    }
                }
                val repoUrl = release.optString("html_url").ifBlank { "https://github.com/Foxythefox2545/FoxAi-Voice/releases" }
                runOnUiThread {
                    if (files.isEmpty()) {
                        status.text = "The latest FoxAI release has no .litertlm model asset yet."
                    } else {
                        status.text = "Found ${files.size} FoxAI-hosted model file(s)."
                        addRepoCard(ModelRepo(
                            release.optString("name", "FoxAI Model Release"),
                            0,
                            0,
                            files,
                            repoUrl
                        ))
                    }
                }
            } catch (error: Exception) {
                runOnUiThread { status.text = error.message ?: "Couldn't check FoxAI releases." }
            }
        }
    }

    private fun addRepoCard(repo: ModelRepo) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(12), dp(13), dp(12))
            background = rounded(Color.rgb(17, 27, 46), 16)
        }
        card.addView(label(repo.id, 14f, Color.WHITE))
        card.addView(label("${repo.files.size} compatible file(s) listed  •  ${repo.downloads} downloads  •  ${repo.likes} likes", 11f, Color.rgb(145, 164, 190)))
        card.addView(Button(this).apply {
            text = "View model files"
            isAllCaps = false
            setOnClickListener { showFiles(repo) }
        })
        results.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    private fun showFiles(repo: ModelRepo) {
        val labels = repo.files.map { file ->
            val size = if (file.size > 0) prettySize(file.size) else "size not reported"
            "${file.name}  •  $size  •  ${DailyCredits.costForBytes(file.size)} credits / reply"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(repo.id)
            .setItems(labels) { _, which -> confirmDownload(repo, repo.files[which]) }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Open model page") { _, _ -> openUrl(repo.sourceUrl ?: "https://huggingface.co/${repo.id}/tree/main") }
            .show()
    }

    private fun confirmDownload(repo: ModelRepo, modelFile: ModelFile) {
        val name = modelFile.name.substringAfterLast("/")
        val target = File(modelsDir, name.replace(Regex("[^A-Za-z0-9._-]"), "_"))
        val sizeText = if (modelFile.size > 0) prettySize(modelFile.size) else "unknown size"
        AlertDialog.Builder(this)
            .setTitle("Download model?")
            .setMessage("${repo.id}\n$name\n$sizeText\n\nThis downloads the model into FoxAI's private storage. The model's host may require you to accept its licence first.")
            .setPositiveButton("Download") { _, _ -> downloadModel(repo, modelFile, target) }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Open repository") { _, _ -> openUrl(repo.sourceUrl ?: "https://huggingface.co/${repo.id}/tree/main") }
            .show()
    }

    private fun downloadModel(repo: ModelRepo, modelFile: ModelFile, target: File) {
        val progress = ProgressDialog(this).apply {
            setTitle("Downloading model")
            setMessage(modelFile.name)
            setProgressStyle(ProgressDialog.STYLE_HORIZONTAL)
            setCancelable(false)
            max = 100
            show()
        }
        status.text = "Downloading ${modelFile.name}…"
        thread {
            var temp: File? = null
            try {
                val encodedPath = modelFile.name.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                val downloadAddress = modelFile.downloadUrl
                    ?: "https://huggingface.co/${repo.id}/resolve/main/$encodedPath"
                val url = URL(downloadAddress)
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 20000
                    readTimeout = 60000
                    setRequestProperty("User-Agent", "FoxAI-Voice-Model-Finder")
                }
                val code = connection.responseCode
                if (code == 401 || code == 403) {
                    connection.disconnect()
                    throw SecurityException("HTTP $code: this model requires access approval or licence acceptance. Open the repository page, sign in and accept its conditions, then download the file in your browser and import it into FoxAI.")
                }
                if (code !in 200..299) throw IllegalStateException("Download server returned HTTP $code.")
                val total = connection.getHeaderFieldLong("Content-Length", modelFile.size)
                if (total > 1_500_000_000L) throw IllegalStateException("This model is larger than FoxAI's 1.5 GB safety limit.")
                if (total > 0 && modelsDir.usableSpace < total + 80_000_000L) {
                    throw IllegalStateException("Not enough free phone storage for this model.")
                }
                temp = File(modelsDir, target.name + ".part")
                var copied = 0L
                connection.inputStream.use { input ->
                    FileOutputStream(temp!!).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            copied += count
                            if (total > 0) {
                                val percent = ((copied * 100) / total).toInt().coerceIn(0, 100)
                                runOnUiThread { progress.progress = percent }
                            }
                        }
                    }
                }
                connection.disconnect()
                if (temp!!.length() == 0L) throw IllegalStateException("The downloaded file was empty.")
                if (target.exists()) target.delete()
                if (!temp!!.renameTo(target)) throw IllegalStateException("Couldn't move the downloaded model into FoxAI storage.")
                getSharedPreferences("foxai", MODE_PRIVATE).edit()
                    .putString("selected_model", target.name)
                    .apply()
                runOnUiThread {
                    progress.dismiss()
                    status.text = "Downloaded ${target.name}. Return to FoxAI; it will appear in your model list."
                    updateCredits()
                    AlertDialog.Builder(this)
                        .setTitle("Model downloaded")
                        .setMessage("${target.name} is ready to load. FoxAI will refresh its model list when you return.")
                        .setPositiveButton("Done") { _, _ -> finish() }
                        .show()
                }
            } catch (error: Exception) {
                temp?.delete()
                runOnUiThread {
                    progress.dismiss()
                    status.text = error.message ?: "Model download failed."
                    AlertDialog.Builder(this)
                        .setTitle("Download failed")
                        .setMessage(error.message ?: "Check your internet connection and try again.")
                        .setPositiveButton("OK", null)
                        .setNeutralButton("Open repository") { _, _ -> openUrl("https://huggingface.co/${repo.id}/tree/main") }
                        .show()
                }
            }
        }
    }

    private fun showModelMaker() {
        val name = EditText(this).apply { hint = "Profile name (e.g. FoxAI Study)" }
        val description = EditText(this).apply { hint = "Short description" }
        val prompt = EditText(this).apply {
            hint = "Instructions for the assistant…"
            minLines = 5
            gravity = Gravity.TOP
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), 0)
            addView(name)
            addView(description)
            addView(prompt, LinearLayout.LayoutParams(-1, dp(150)))
        }
        AlertDialog.Builder(this)
            .setTitle("FoxAI Model Maker")
            .setMessage("Create a reusable .fap assistant profile. This customizes an existing model; it does not train new neural-network weights.")
            .setView(form)
            .setPositiveButton("Create .fap") { _, _ ->
                val cleanName = name.text.toString().trim()
                val cleanPrompt = prompt.text.toString().trim()
                if (cleanName.isBlank() || cleanPrompt.length < 20) {
                    Toast.makeText(this, "Add a name and at least 20 characters of instructions.", Toast.LENGTH_LONG).show()
                } else {
                    try {
                        val desc = description.text.toString().trim()
                        val id = cleanName.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9._-]+"), "-").trim('-').take(70).ifBlank { "custom-profile" }
                        val manifest = JSONObject()
                            .put("format", "foxai-fap")
                            .put("version", 1)
                            .put("id", id)
                            .put("name", cleanName.take(80))
                            .put("description", desc.take(240))
                            .put("systemPrompt", cleanPrompt.take(12000))
                        val output = File(packsDir, "$id.fap")
                        ZipOutputStream(FileOutputStream(output)).use { zip ->
                            zip.putNextEntry(ZipEntry("manifest.json"))
                            zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                            zip.closeEntry()
                        }
                        getSharedPreferences("foxai", MODE_PRIVATE).edit()
                            .putString("selected_fap", output.name)
                            .apply()
                        Toast.makeText(this, "Created ${output.name}. Return to FoxAI and choose it in Extensions.", Toast.LENGTH_LONG).show()
                        setResult(RESULT_OK, Intent().putExtra("fap_created", output.name))
                    } catch (error: Exception) {
                        Toast.makeText(this, error.message ?: "Couldn't create profile.", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateCredits() {
        val left = DailyCredits.remaining(this)
        credits.text = "Daily credits: $left / ${DailyCredits.allowance()}  •  reset automatically each day"
    }

    private fun openUrl(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { Toast.makeText(this, "Couldn't open link.", Toast.LENGTH_SHORT).show() }
    }

    private fun label(text: String, size: Float, color: Int) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        setPadding(0, dp(7), 0, dp(7))
    }

    private fun prettySize(bytes: Long): String =
        if (bytes >= 1_000_000_000L) String.format(Locale.US, "%.2f GB", bytes / 1_000_000_000.0)
        else String.format(Locale.US, "%.0f MB", bytes / 1_000_000.0)

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int) = android.graphics.drawable.GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }
}
