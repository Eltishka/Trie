package org.example.application.service

import org.example.application.dto.request.Request
import org.example.application.dto.response.Response

interface ForwardService {
    fun forwardForAnswer(address: String, request: Request): Response
    fun forwardToNotify(address: String, request: Request): Void
}