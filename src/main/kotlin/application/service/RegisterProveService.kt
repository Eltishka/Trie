package org.example.application.service

import org.example.application.dto.request.RegisterRequest
import org.example.application.dto.response.Response

interface RegisterProveService {
    fun initializeProving(request: RegisterRequest): Response
    fun verifyProve(request: RegisterRequest): Boolean
}