package org.example.application.dto.request

data class FindRequest(val domain: String, val level: Int, override val requestBeforeDeserialization: String) :
    Request(requestBeforeDeserialization)