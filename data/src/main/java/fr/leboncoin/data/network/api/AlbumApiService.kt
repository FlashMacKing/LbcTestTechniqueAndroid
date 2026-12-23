package fr.leboncoin.data.network.api

import fr.leboncoin.data.network.model.AlbumDto
import retrofit2.http.GET

internal interface AlbumApiService {

    @GET("technical-test.json")
    suspend fun getAlbums(): List<AlbumDto>

    companion object {
        const val BASE_URL = "https://leboncoin.github.io/android-technical-test/"
    }
}
