package com.lisa.ai.core.network

import com.lisa.ai.core.common.ChatMessage
import com.lisa.ai.core.common.MessageRole
import com.lisa.ai.core.common.PersonalityMode
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiApiClientTest {

    @Test
    fun buildsValidPayloadWithSystemInstructionAndImage() {
        val payload = GeminiApiClient.buildGeneratePayload(
            GeminiRequest(
                apiKey = "test-key",
                model = "gemini-3.5-flash-lite",
                systemPrompt = "You are Lisa",
                history = listOf(
                    ChatMessage(role = MessageRole.USER, content = "Hi", mode = PersonalityMode.GIRLFRIEND),
                    ChatMessage(role = MessageRole.ASSISTANT, content = "Hey!", mode = PersonalityMode.GIRLFRIEND)
                ),
                userMessage = "Explain this screen",
                temperature = 0.6f,
                maxOutputTokens = 512,
                imagePart = GeminiImagePart("image/png", "AAAA")
            )
        )
        val json = JSONObject(payload)
        assertEquals("You are Lisa", json.getJSONObject("systemInstruction").getJSONArray("parts").getJSONObject(0).getString("text"))
        assertEquals(3, json.getJSONArray("contents").length())
        val lastParts = json.getJSONArray("contents").getJSONObject(2).getJSONArray("parts")
        assertEquals(2, lastParts.length())
        assertEquals("image/png", lastParts.getJSONObject(0).getJSONObject("inlineData").getString("mimeType"))
    }

    @Test
    fun parsesReplyAndModelsResponseAndSkipsDeprecated() {
        val replyJson = """{"candidates":[{"content":{"parts":[{"text":"Hello "},{"text":"Jaan!"}]}}]}"""
        assertEquals("Hello Jaan!", GeminiApiClient.parseGenerateResponse(replyJson).getOrThrow())

        val modelsJson = """
            {"models":[
              {"name":"models/gemini-2.5-flash","displayName":"Gemini 2.5 Flash","supportedGenerationMethods":["generateContent"]},
              {"name":"models/gemini-3.8-flash","displayName":"Gemini 3.8 Flash","supportedGenerationMethods":["generateContent"]},
              {"name":"models/gemini-3.5-flash-lite","displayName":"Gemini 3.5 Flash-Lite","supportedGenerationMethods":["generateContent"]},
              {"name":"models/gemini-3.8-flash-tts","displayName":"TTS","supportedGenerationMethods":["generateContent"]},
              {"name":"models/text-embedding-004","displayName":"Embedding","supportedGenerationMethods":["embedContent"]}
            ]}
        """.trimIndent()
        val parsed = GeminiApiClient.parseModelsResponse(modelsJson)
        assertEquals(2, parsed.size)
        assertEquals("gemini-3.5-flash-lite", parsed[0].id)
        assertEquals("gemini-3.8-flash", parsed[1].id)
    }

    @Test
    fun buildsFallbackChainExcludingLegacyDeprecated() {
        val chain = GeminiApiClient.buildFallbackChain("gemini-2.5-flash")
        assertTrue(!chain.contains("gemini-2.5-flash"))
        assertEquals("gemini-3.5-flash-lite", chain.first())
        assertTrue(chain.contains("gemini-3.8-flash"))
    }

    @Test
    fun mapsHttpErrorsClearly() {
        val msg401 = GeminiApiClient.extractApiError(401, """{"error":{"message":"API key invalid"}}""")
        assertTrue(msg401.contains("Authentication failed"))
        val msg429 = GeminiApiClient.extractApiError(429, "")
        assertTrue(msg429.contains("quota exceeded"))
        assertTrue(GeminiApiClient.isModelUnavailableError(404, "not found"))
    }
}
