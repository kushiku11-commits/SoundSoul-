package com.example.data.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.flow.Flow

data class GroundingSource(
    val title: String,
    val uri: String
)

enum class AiEngineMode(
    val labelRu: String,
    val subtitleRu: String,
    val badgeText: String
) {
    SEARCH_GROUNDING(
        labelRu = "Поиск трендов",
        subtitleRu = "Google Search Grounding · актуальные данные",
        badgeText = "gemini-4-hydrogen + Google Search"
    ),
    HIGH_THINKING(
        labelRu = "Стратег-аналитик",
        subtitleRu = "Режим глубокого мышления (High Thinking)",
        badgeText = "gemini-4-carbon · Thinking HIGH"
    )
}

class MusicMatchAiRepository {

    private val systemPrompt = """
        Ты — продуктовый стратег, медиа-продюсер и аналитик данных стартапа «Music Match» (медиа + сервис музыкальной совместимости, где Spotify Blend используется как входной инструмент, а цель — бренд, комьюнити, ивенты Music Match Night, B2B-партнерства и собственный алгоритм совместимости).
        Основатель — взрослый предприниматель (33+), ориентируется на рынок Казахстана (валюта ₸ / KZT, учет законодательства РК о персональных данных) и русскоязычный Threads / Instagram / TikTok.
        Отвечай структурированно, конкретно, без воды и инфоцыганских клише. Приводи конкретные формулировки постов, метрики, шаги и расчеты. Отвечай на русском языке.
    """.trimIndent()

    // Search Grounding model: gemini-4-hydrogen with Google Search tool
    private val searchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            tools = listOf(Tool.googleSearch()),
            systemInstruction = content { text(systemPrompt) }
        )
    }

    // High Thinking model: gemini-4-carbon with ThinkingLevel.HIGH and NO maxOutputTokens
    private val thinkingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )
    }

    fun streamSearchGrounded(prompt: String): Flow<GenerateContentResponse> {
        return searchModel.generateContentStream(prompt)
    }

    fun streamHighThinking(prompt: String): Flow<GenerateContentResponse> {
        return thinkingModel.generateContentStream(prompt)
    }

    fun extractGroundingSources(response: GenerateContentResponse): List<GroundingSource> {
        val chunks = response.candidates.firstOrNull()?.groundingMetadata?.groundingChunks.orEmpty()
        return chunks.mapNotNull { chunk ->
            val web = chunk.web
            val uri = web?.uri
            if (!uri.isNullOrBlank()) {
                GroundingSource(
                    title = web.title?.takeIf { it.isNotBlank() } ?: uri,
                    uri = uri
                )
            } else {
                null
            }
        }
    }
}
