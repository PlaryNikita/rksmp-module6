package ru.golovach.m6z1.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import ru.golovach.m6z1.data.remote.PhotoDto
import ru.golovach.m6z1.data.remote.PicsumApi
import ru.golovach.m6z1.domain.model.Photo
import ru.golovach.m6z1.domain.repository.PhotoRepository
import java.io.OutputStream

private fun PhotoDto.toDomain() = Photo(id, author, width, height, url, downloadUrl)

class PhotoRepositoryImpl(private val api: PicsumApi, private val http: OkHttpClient) : PhotoRepository {
    private var cache: List<Photo> = emptyList()

    override suspend fun getPhotos(): List<Photo> = api.getPhotos().map { it.toDomain() }.also { cache = it }

    override suspend fun getPhoto(id: String): Photo? = cache.firstOrNull { it.id == id }

    // скачивание оригинала и запись в поток, полученный через SAF
    override suspend fun download(photo: Photo, out: OutputStream) = withContext(Dispatchers.IO) {
        http.newCall(Request.Builder().url(photo.downloadUrl).build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body!!.byteStream().use { it.copyTo(out) }
        }
        Unit
    }
}
