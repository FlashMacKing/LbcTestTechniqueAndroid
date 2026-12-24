package fr.leboncoin.data.remote.api

import fr.leboncoin.data.remote.model.TrackDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

internal interface AlbumApiService {

    /** Answers 304 without a body when the feed still has this [etag]. */
    @GET("technical-test.json")
    suspend fun getTracks(@Header("If-None-Match") etag: String?): Response<List<TrackDto>>

    companion object {
        const val BASE_URL = "https://leboncoin.github.io/android-technical-test/"
    }
}
