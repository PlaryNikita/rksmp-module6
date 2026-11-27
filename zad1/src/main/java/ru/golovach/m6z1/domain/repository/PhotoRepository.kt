package ru.golovach.m6z1.domain.repository

import ru.golovach.m6z1.domain.model.Photo
import java.io.OutputStream

interface PhotoRepository {
    suspend fun getPhotos(): List<Photo>
    suspend fun getPhoto(id: String): Photo?
    suspend fun download(photo: Photo, out: OutputStream)
}
