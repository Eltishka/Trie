package org.example.application.service.requestprocesser.impl

import org.example.application.dto.request.FindRequest
import org.example.application.dto.request.Request
import org.example.application.dto.response.FindResponse
import org.example.application.dto.response.Response
import org.example.application.dto.response.ResponseStatus
import org.example.application.service.ForwardService
import org.example.application.service.child.ChildAddressSelector
import org.example.application.service.child.ChildAvailabilityService
import org.example.application.service.requestprocesser.RequestProcesser
import org.example.domain.ChildNode
import org.example.domain.TrieNode
import org.example.domain.service.TrieNodeService

class FindServiceImpl(
    private val trieNodeService: TrieNodeService,
    private val childAddressSelector: ChildAddressSelector,
    private val forwardService: ForwardService,
    private val childAvailabilityService: ChildAvailabilityService
) : RequestProcesser {

    override fun process(request: Request): Response {
        return findAddress(request as FindRequest)
    }

    private fun findAddress(request: FindRequest): FindResponse {
        var prefix = request.domain
        if (prefix.length != TrieNode.DOMAIN_LENGTH || request.level > TrieNode.MAX_LEVEL) {
            return FindResponse(ResponseStatus.ERROR)
        }
        if (request.level == TrieNode.MAX_LEVEL) {
            return buildResponseOnMaxLevel(request.domain)
        }
        while (prefix.length > request.level) {
            val symbol: Char = prefix.last()
            prefix = prefix.dropLast(1)
            trieNodeService.getTrieNode(prefix)?.let {
                while (true) {
                    val child: ChildNode = childAddressSelector.selectChild(it, symbol)
                        ?: return FindResponse(ResponseStatus.NOT_FOUND)
                    val response: FindResponse = forwardService.forward(
                        child.address,
                        FindRequest(prefix, prefix.length + 1, request.requestBeforeDeserialization)
                    ) as FindResponse
                    when (response.status) {
                        ResponseStatus.UNAVAILABLE -> childAvailabilityService.punish(symbol, it, child)
                        else -> return response
                    }
                }
            }
        }

        return FindResponse(ResponseStatus.NOT_MY_NODE)

    }

    private fun buildResponseOnMaxLevel(domain: String): FindResponse {
        val address = trieNodeService.getTrieNode(domain.dropLast(1))?.childrenMap[domain.last()]?.last()?.address
        return if (address == null) {
            FindResponse(ResponseStatus.NOT_FOUND)
        } else {
            FindResponse(
                ResponseStatus.SUCCESS, address
            )
        }
    }
}
