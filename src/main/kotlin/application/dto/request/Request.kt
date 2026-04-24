package org.example.application.dto.request

open class Request(open val requestBeforeDeserialization: String?, val timestamp: Long = System.currentTimeMillis())