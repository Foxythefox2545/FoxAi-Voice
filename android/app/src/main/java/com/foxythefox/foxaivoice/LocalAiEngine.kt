package com.foxythefox.foxaivoice

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import java.io.File

class LocalAiEngine(context: Context) {
    companion object {
        const val DEFAULT_SYSTEM_INSTRUCTION = "You are FoxAI, a helpful and concise voice assistant. Reply in the same language as the user, including Persian or English."
    }
    private val cachePath = context.cacheDir.absolutePath
    private var engine: Engine? = null
    private var conversation: Conversation? = null

    fun load(modelFile: File, systemInstruction: String = DEFAULT_SYSTEM_INSTRUCTION) {
        close()
        require(modelFile.exists() && modelFile.length() > 0L) { "Model file is missing or empty." }
        val loadedEngine = Engine(
            EngineConfig(
                modelPath = modelFile.absolutePath,
                backend = Backend.CPU(),
                cacheDir = cachePath
            )
        )
        loadedEngine.initialize()
        val loadedConversation = loadedEngine.createConversation(
            ConversationConfig(
                systemInstruction = Contents.of(
                    systemInstruction
                ),
                maxOutputToken = 256
            )
        )
        engine = loadedEngine
        conversation = loadedConversation
    }

    @Synchronized
    fun generate(prompt: String): String {
        val active = conversation ?: error("No local model is loaded.")
        return active.sendMessage(prompt).toString().ifBlank { "I couldn't create a response. Please try again." }
    }

    @Synchronized
    fun close() {
        conversation?.close()
        conversation = null
        engine?.close()
        engine = null
    }
}
