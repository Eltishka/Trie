package org.example.application.service.requestprocesser

import org.example.application.dto.request.RegisterRequest
import org.example.application.dto.response.RegisterResponse
import org.example.application.dto.response.Response
import org.example.application.service.requestprocesser.RequestProcesser

interface RegisterService: RequestProcesser {
    fun register(registerRequest: RegisterRequest): Response
}