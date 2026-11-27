package ru.golovach.m6z1.domain.usecase

import ru.golovach.m6z1.domain.model.Photo
import ru.golovach.m6z1.domain.repository.PhotoRepository
import java.io.OutputStream

class GetPhotosUseCase(private val repo: PhotoRepository) {
    suspend operator fun invoke(): List<Photo> = repo.getPhotos()
}

class GetPhotoUseCase(private val repo: PhotoRepository) {
    suspend operator fun invoke(id: String): Photo? = repo.getPhoto(id)
}

class DownloadPhotoUseCase(private val repo: PhotoRepository) {
    suspend operator fun invoke(photo: Photo, out: OutputStream) = repo.download(photo, out)
}
