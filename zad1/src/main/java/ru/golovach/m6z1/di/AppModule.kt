package ru.golovach.m6z1.di

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ru.golovach.m6z1.data.remote.PicsumApi
import ru.golovach.m6z1.data.repository.PhotoRepositoryImpl
import ru.golovach.m6z1.domain.usecase.DownloadPhotoUseCase
import ru.golovach.m6z1.domain.usecase.GetPhotoUseCase
import ru.golovach.m6z1.domain.usecase.GetPhotosUseCase
import java.util.concurrent.TimeUnit

// Ручное внедрение зависимостей
object AppModule {
    private val http = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()
    private val api: PicsumApi = Retrofit.Builder()
        .baseUrl("https://picsum.photos/")
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(PicsumApi::class.java)
    private val repository = PhotoRepositoryImpl(api, http)

    val getPhotos = GetPhotosUseCase(repository)
    val getPhoto = GetPhotoUseCase(repository)
    val downloadPhoto = DownloadPhotoUseCase(repository)
}
