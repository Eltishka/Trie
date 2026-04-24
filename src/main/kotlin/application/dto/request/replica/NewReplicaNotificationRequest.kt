package org.example.application.dto.request.replica

import org.example.application.dto.request.Request

data class NewReplicaNotificationRequest(val prefix: String, val replicaAddress: String) : Request(null)