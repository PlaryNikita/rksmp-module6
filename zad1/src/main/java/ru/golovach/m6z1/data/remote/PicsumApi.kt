package ru.golovach.m6z1.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

// DTO — ответ https://picsum.photos/v2/list
data class PhotoDto(
    val id: String,
    val author: String,
    val width: Int,
    val height: Int,
    val url: String,
    @SerializedName("download_url") val downloadUrl: String
)

interface PicsumApi {
    @GET("v2/list")
    suspend fun getPhotos(@Query("page") page: Int = 1, @Query("limit") limit: Int = 30): List<PhotoDto>
}
