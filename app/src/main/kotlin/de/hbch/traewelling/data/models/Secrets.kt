package de.hbch.traewelling.data.models

data class Secrets(
    val jwt: String = "",
    val refreshToken: String = "",
    val authState: String = ""
)
