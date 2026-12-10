package com.example

import com.example.data.model.AssistantRequestDto
import com.example.data.remote.ApiResult
import com.example.data.remote.AssistantApiClient
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress

class ExampleUnitTest {

    @Test
    fun apiClient_verifiesAuthStatusAndHybridChatEndToEnd() = runTest {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val port = server.address.port
        val validToken = "test-sufaira-token-123"

        server.createContext("/v1/status") { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization")
            if (auth != "Bearer $validToken") {
                val err = """{"error_code":"UNAUTHORIZED","detail":"Invalid token","detail_bn":"প্রমাণীকরণ ব্যর্থ হয়েছে।"}"""
                val bytes = err.toByteArray(Charsets.UTF_8)
                exchange.sendResponseHeaders(401, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            } else {
                val ok = """
                    {
                      "status": "ok",
                      "service": "Sufaira Akter Hybrid AI Backend",
                      "version": "1.0.0",
                      "auth_required": true,
                      "providers": [
                        {"provider":"openai","role":"primary","configured":true,"healthy":true,"model":"gpt-4o-mini"},
                        {"provider":"gemini","role":"fallback","configured":true,"healthy":true,"model":"gemini-2.5-flash"}
                      ]
                    }
                """.trimIndent()
                val bytes = ok.toByteArray(Charsets.UTF_8)
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
        }

        server.createContext("/v1/assistant/chat") { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization")
            if (auth != "Bearer $validToken") {
                exchange.sendResponseHeaders(401, 0)
                exchange.responseBody.close()
                return@createContext
            }
            val body = """
                {
                  "reply_bn": "আমি সুফাইরা আক্তার। বলুন, আপনাকে কীভাবে সাহায্য করতে পারি?",
                  "intent_summary_bn": "পরিচয় ও শুভেচ্ছা",
                  "provider_used": "gemini",
                  "fallback_triggered": true,
                  "needs_clarification": false,
                  "steps": [],
                  "provider_statuses": [],
                  "request_id": "req-1"
                }
            """.trimIndent()
            val bytes = body.toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }

        server.start()
        try {
            val client = AssistantApiClient()
            val baseUrl = "http://127.0.0.1:$port"

            // 1. Invalid token should fail cleanly with 401
            val badStatus = client.fetchStatus(baseUrl, "wrong-token")
            assertTrue(badStatus is ApiResult.Error)
            assertEquals(401, (badStatus as ApiResult.Error).httpCode)

            // 2. Valid token returns OpenAI + Gemini live status
            val okStatus = client.fetchStatus(baseUrl, validToken)
            assertTrue(okStatus is ApiResult.Success)
            val statusData = (okStatus as ApiResult.Success).data
            assertEquals("ok", statusData.status)
            assertEquals(2, statusData.providers.size)
            assertTrue(statusData.providers.all { it.healthy })

            // 3. Chat request parses Gemini fallback response & Bengali reply
            val chatRes = client.sendChat(
                baseUrl = baseUrl,
                clientToken = validToken,
                payload = AssistantRequestDto(message = "তুমি কে?"),
            )
            assertTrue(chatRes is ApiResult.Success)
            val chatData = (chatRes as ApiResult.Success).data
            assertEquals("gemini", chatData.providerUsed)
            assertTrue(chatData.fallbackTriggered)
            assertTrue(chatData.replyBn.contains("সুফাইরা আক্তার"))
        } finally {
            server.stop(0)
        }
    }
}
