package org.example.application.dto.request.replica

import org.example.application.dto.request.Request

data class NewChildReplicaNotificationRequest(val prefix: String, val symbol: Char, val childReplicaAddress: String) : Request(null)
