package org.example.application.service.requestprocesser

import org.example.application.dto.request.Request
import org.example.application.dto.response.Response

interface RequestProcesser {
    fun process(request: Request): Response
}