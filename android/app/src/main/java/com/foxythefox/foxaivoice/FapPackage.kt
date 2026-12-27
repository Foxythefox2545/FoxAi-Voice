package com.foxythefox.foxaivoice

import org.json.JSONObject
import java.io.File
import java.util.zip.ZipFile

data class FapPackage(
    val id: String,
    val name: String,
    val description: String,
    val systemPrompt: String
) {
    companion object {
        fun read(file: File): FapPackage {
            require(file.isFile && file.length() in 1..(2L * 1024L * 1024L)) {
                "FAP package is missing or larger than the 2 MB package limit."
            }
            ZipFile(file).use { zip ->
                val entry = zip.getEntry("manifest.json")
                    ?: throw IllegalArgumentException("This FAP package has no manifest.json.")
                require(!entry.isDirectory && entry.size in 1..65536) {
                    "FAP manifest is invalid or too large."
                }
                val json = zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }
                val manifest = JSONObject(json)
                require(manifest.optString("format") == "foxai-fap") {
                    "This is not a FoxAI FAP package."
                }
                require(manifest.optInt("version", -1) == 1) {
                    "Unsupported FAP package version."
                }
                val id = manifest.optString("id").take(80)
                val name = manifest.optString("name").take(80)
                val description = manifest.optString("description").take(240)
                val prompt = manifest.optString("systemPrompt").trim()
                require(id.matches(Regex("[A-Za-z0-9._-]{1,80}"))) { "Invalid FAP package ID." }
                require(name.isNotBlank() && prompt.length in 20..12000) {
                    "FAP package needs a name and a system prompt (20–12000 characters)."
                }
                return FapPackage(id, name, description, prompt)
            }
        }
    }
}
