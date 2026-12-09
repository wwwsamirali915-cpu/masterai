package com.example.data.ai

import android.graphics.Bitmap
import com.example.data.preferences.AppLanguage
import kotlinx.coroutines.flow.Flow

data class ConversationTurn(
    val isUser: Boolean,
    val text: String,
    val language: AppLanguage = AppLanguage.AUTO,
    val isPlaceholderAi: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

sealed interface AiStreamState {
    data object Loading : AiStreamState
    data class Streaming(val partialText: String) : AiStreamState
    data class Success(val text: String, val isPlaceholder: Boolean = false) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

interface AiRepository {
    val isCloudAiConnected: Boolean

    fun askAssistant(
        prompt: String,
        detectedLanguage: AppLanguage,
        preferredName: String,
        history: List<ConversationTurn>,
        memoryContext: List<String>,
        screenContext: String? = null
    ): Flow<AiStreamState>

    fun analyzeImage(
        bitmap: Bitmap,
        prompt: String,
        detectedLanguage: AppLanguage,
        preferredName: String
    ): Flow<AiStreamState>
}
