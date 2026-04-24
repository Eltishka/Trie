package org.example.domain.repo

import org.example.application.dto.request.Request
import org.example.application.dto.response.Response

interface ChildClient {
    fun sendRequest(request: Request): Response
}