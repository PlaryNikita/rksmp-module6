package ru.golovach.m6z3.domain.model

data class User(
    val id: Int,
    val firstName: String,
    val lastName: String,
    val username: String,
    val email: String,
    val image: String?,
    val phone: String? = null,
    val age: Int? = null,
    val company: String? = null
) {
    val fullName get() = "$firstName $lastName"
}
