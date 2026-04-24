package org.example.application.dto.request.replica

import org.example.application.dto.request.Request

data class NewDomainNotificationRequest(
    val domain: String,
    val address: String,
    val prove: String,
    override val requestBeforeDeserialization: String?
): Request(requestBeforeDeserialization)
