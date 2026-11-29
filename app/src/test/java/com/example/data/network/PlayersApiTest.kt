package com.example.data.network

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PlayersApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: PlayersApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = PlayersApi(
            client = OkHttpClient(),
            baseUrl = server.url("/").toString(),
            delayFn = {},
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `parses providers with translations, without translations, and unknown new type`() = runTest {
        val sampleJson = """
            {
              "data": [
                {
                  "type": "Alloha",
                  "iframeUrl": "https://api.embf.net/embed/526",
                  "translations": [
                    {
                      "id": 66,
                      "name": "Дублированный",
                      "quality": "BDRip",
                      "iframeUrl": "https://api.embf.net/embed/526?translation=66"
                    },
                    {
                      "id": 77,
                      "name": "Гоблин",
                      "quality": "HDRip",
                      "iframeUrl": "https://api.embf.net/embed/526?translation=77"
                    }
                  ],
                  "extraUnknownField": true
                },
                {
                  "type": "Collaps",
                  "iframeUrl": "https://api.datavex.ws/embed/collaps/526"
                },
                {
                  "type": "FutureNewProvider",
                  "iframeUrl": "https://future.example/embed/526",
                  "translations": []
                },
                {
                  "type": "BrokenProvider",
                  "iframeUrl": ""
                }
              ]
            }
        """.trimIndent()

        server.enqueue(MockResponse().setResponseCode(200).setBody(sampleJson))

        val providers = api.fetchPlayers(526L)

        val recorded = server.takeRequest()
        assertEquals("https://fixtyflux.cfd", recorded.getHeader("Origin"))
        assertEquals("https://fixtyflux.cfd/", recorded.getHeader("Referer"))
        assertEquals("/api/players?kinopoisk=526", recorded.path)

        assertEquals(4, providers.size)

        val alloha = providers[0]
        assertEquals("Alloha", alloha.type)
        assertEquals("https://api.embf.net/embed/526", alloha.iframeUrl)
        assertEquals(2, alloha.translationsCount)
        assertEquals("BDRip", alloha.firstQuality)
        assertTrue(alloha.isAvailable)

        val collaps = providers[1]
        assertEquals("Collaps", collaps.type)
        assertEquals(0, collaps.translationsCount)
        assertNull(collaps.firstQuality)
        assertTrue(collaps.isAvailable)

        val future = providers[2]
        assertEquals("FutureNewProvider", future.type)
        assertEquals("https://future.example/embed/526", future.iframeUrl)
        assertTrue(future.isAvailable)

        val broken = providers[3]
        assertEquals("BrokenProvider", broken.type)
        assertFalse(broken.isAvailable)
    }

    @Test
    fun `retries 500 then 500 then 200 and succeeds`() = runTest {
        server.enqueue(MockResponse().setResponseCode(500).setBody("err1"))
        server.enqueue(MockResponse().setResponseCode(500).setBody("err2"))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"data":[{"type":"Turbo","iframeUrl":"https://turbo.example/526","translations":[]}]}"""
            )
        )

        val providers = api.fetchPlayers(526L)

        assertEquals(3, server.requestCount)
        assertEquals(1, providers.size)
        assertEquals("Turbo", providers[0].type)
    }

    @Test
    fun `404 fails immediately without retries`() = runTest {
        server.enqueue(MockResponse().setResponseCode(404).setBody("not found"))

        var caughtStatus: Int? = null
        try {
            api.fetchPlayers(526L)
        } catch (e: HttpStatusException) {
            caughtStatus = e.statusCode
        }

        assertEquals(404, caughtStatus)
        assertEquals(1, server.requestCount)
    }
}
