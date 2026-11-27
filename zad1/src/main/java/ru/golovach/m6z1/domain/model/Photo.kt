package ru.golovach.m6z1.domain.model

data class Photo(
    val id: String,
    val author: String,
    val width: Int,
    val height: Int,
    val pageUrl: String,
    val downloadUrl: String
) {
    // превью: picsum умеет отдавать уменьшенную копию по id
    val thumbnailUrl: String get() = "https://picsum.photos/id/$id/300/200"
}
