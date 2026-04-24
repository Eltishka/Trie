package org.example.application.service

import org.example.application.dto.request.Request

interface DeserializationService {
    fun getTimestamp(request: Request): Long
}