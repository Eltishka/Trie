package org.example.application.service.requestprocesser

import org.example.application.dto.request.FindRequest
import org.example.application.dto.response.FindResponse
import org.example.application.service.requestprocesser.RequestProcesser

interface FindService: RequestProcesser {
    fun findAddress(request: FindRequest): FindResponse?
}