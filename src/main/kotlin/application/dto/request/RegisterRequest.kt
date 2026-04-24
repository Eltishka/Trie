package org.example.application.dto.request

data class RegisterRequest(
    val domain: String,
    val level: Int,
    val address: String,
    val prove: String?,
    override val requestBeforeDeserialization: String
) :
    Request(requestBeforeDeserialization)
