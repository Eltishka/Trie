package org.example.application.dto.response

data class FindResponse(override val status: ResponseStatus, val address: String? = null): Response(status)