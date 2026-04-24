package org.example.application.dto.request.replica

import org.example.application.dto.request.Request

data class NewChildNotificationRequest(
    override val requestBeforeDeserialization: String?,
    val prefix: String,
    val replicas: List<String>,
    val prove: String) :
    Request(requestBeforeDeserialization)
