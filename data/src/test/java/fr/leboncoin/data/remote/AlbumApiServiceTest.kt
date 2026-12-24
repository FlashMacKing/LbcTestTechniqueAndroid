package fr.leboncoin.data.remote

import fr.leboncoin.data.di.NetworkModule
import fr.leboncoin.data.remote.api.AlbumApiService
import fr.leboncoin.data.remote.model.FeedDto
import fr.leboncoin.data.remote.model.TrackDto
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AlbumApiServiceTest {

    private val requests = mutableListOf<Request>()

    @Test
    fun `requests the feed and ignores unknown fields`() = runTest {
        val response = service(code = 200, body = FEED).getTracks(etag = null)

        val request = requests.single()
        assertEquals("https://leboncoin.github.io/android-technical-test/technical-test.json", request.url.toString())
        assertEquals(null, request.header("If-None-Match"))
        assertEquals(
            FeedDto(listOf(TrackDto(id = 1, albumId = 3, title = "t", url = "u", thumbnailUrl = "tu"))),
            response.body(),
        )
        assertEquals("W/\"new\"", response.headers()["ETag"])
    }

    @Test
    fun `leaves out and counts the tracks that cannot be read`() = runTest {
        val broken = listOf(
            """{"albumId":3,"title":"no id"}""",
            """{"id":2,"albumId":3,"title":null}""",
            """{"id":3,"albumId":{},"title":"wrong type"}""",
            """{"id":4,"albumId":3,"title":5}""",
            "null",
            "[]",
        )
        val feed = (broken + """{"id":9,"albumId":3,"title":"t","url":null}""").joinToString(prefix = "[", postfix = "]")

        val response = service(code = 200, body = feed).getTracks(etag = null)

        val withoutImages = TrackDto(id = 9, albumId = 3, title = "t", url = "", thumbnailUrl = "")
        assertEquals(FeedDto(listOf(withoutImages), brokenCount = 6), response.body())
    }

    @Test
    fun `a body that is not a list of tracks is an error`() {
        listOf("<html>", """{"error":"down"}""", """[{"id":1,""").forEach { body ->
            assertThrows(body, SerializationException::class.java) {
                runBlocking { service(code = 200, body = body).getTracks(etag = null) }
            }
        }
    }

    @Test
    fun `sends the etag unchanged, and reads an answer without a body`() = runTest {
        val response = service(code = 304, body = "").getTracks(etag = "W/\"old\"")

        assertEquals("W/\"old\"", requests.single().header("If-None-Match"))
        assertEquals(304, response.code())
        assertEquals(null, response.body())
    }

    private fun service(code: Int, body: String): AlbumApiService {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                requests += chain.request()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("")
                    .header("ETag", "W/\"new\"")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        return NetworkModule.provideAlbumApiService(NetworkModule.provideRetrofit(client, NetworkModule.provideJson()))
    }

    private companion object {
        const val FEED =
            """[{"id":1,"albumId":3,"title":"t","url":"u","thumbnailUrl":"tu","unknown":true}]"""
    }
}
