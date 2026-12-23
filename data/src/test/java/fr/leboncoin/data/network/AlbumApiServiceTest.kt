package fr.leboncoin.data.network

import fr.leboncoin.data.di.NetworkModule
import fr.leboncoin.data.network.model.AlbumDto
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumApiServiceTest {

    @Test
    fun `requests the feed and ignores unknown fields`() = runTest {
        var requestedUrl: String? = null
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                requestedUrl = chain.request().url.toString()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(FEED.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        val retrofit = NetworkModule.provideRetrofit(client, NetworkModule.provideJson())

        val albums = NetworkModule.provideAlbumApiService(retrofit).getAlbums()

        assertEquals("https://leboncoin.github.io/android-technical-test/technical-test.json", requestedUrl)
        assertEquals(listOf(AlbumDto(id = 1, albumId = 3, title = "t", url = "u", thumbnailUrl = "tu")), albums)
    }

    private companion object {
        const val FEED =
            """[{"id":1,"albumId":3,"title":"t","url":"u","thumbnailUrl":"tu","unknown":true}]"""
    }
}
