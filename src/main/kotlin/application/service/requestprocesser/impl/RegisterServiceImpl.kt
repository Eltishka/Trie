package org.example.application.service.requestprocesser.impl

import org.example.application.dto.request.RegisterRequest
import org.example.application.dto.request.Request
import org.example.application.dto.response.RegisterResponse
import org.example.application.dto.response.Response
import org.example.application.dto.response.ResponseStatus
import org.example.application.service.DeserializationService
import org.example.application.service.MachineService
import org.example.application.service.RegisterProveService
import org.example.application.service.child.ChildAddressSelector
import org.example.application.service.requestprocesser.RequestProcesser
import org.example.domain.ChildNode
import org.example.domain.ReplicaNode
import org.example.domain.ReplicaStatus
import org.example.domain.Reputation.Companion.DEFAULT_REPUTATION
import org.example.domain.TrieNode
import org.example.domain.TrieNode.Companion.MAX_LEVEL
import org.example.domain.service.TrieNodeService

class RegisterServiceImpl(
    private val trieNodeService: TrieNodeService,
    private val machineService: MachineService,
    private val deserializationService: DeserializationService,
    private val proveService: RegisterProveService,
    private val childAddressSelector: ChildAddressSelector
) : RequestProcesser {
    override fun process(request: Request): Response {
        return register(request as RegisterRequest)
    }

    private fun register(registerRequest: RegisterRequest): Response {
        val prefix = registerRequest.domain.take(registerRequest.level)
        val trieNode = trieNodeService.getTrieNode(prefix) ?: return RegisterResponse(ResponseStatus.NOT_MY_NODE)

        if (registerRequest.domain.length != TrieNode.DOMAIN_LENGTH || registerRequest.level > MAX_LEVEL) {
            return RegisterResponse(ResponseStatus.ERROR)
        }
        if (registerRequest.prove == null) {
            return proveService.initializeProving(registerRequest)
        }
        if (!proveService.verifyProve(registerRequest)) {
            return RegisterResponse(ResponseStatus.ERROR)
        }

        if (registerRequest.level == MAX_LEVEL) {
            return registerEndPoint(registerRequest)
        }
        val child: ChildNode? = childAddressSelector.selectChild(trieNode, prefix.last())
        val response = if (child == null) {
            registerBranch(registerRequest, registerRequest.level + 1, listOf())
        } else {
            RegisterResponse(ResponseStatus.REDIRECT, child.address)
        }

        return enrichResponseWithRequestedLevelNodeIfNeeded(registerRequest, response)
    }

    private fun enrichResponseWithRequestedLevelNodeIfNeeded(
        request: RegisterRequest, response: RegisterResponse
    ): RegisterResponse {
        val prefix: String = request.domain.take(request.level)
        trieNodeService.getTrieNode(prefix)?.let {
            if (trieNodeService.isReplicationNecessary(it)) {
                trieNodeService.addReplica(prefix, request.address)
                return RegisterResponse(response.status, response.address, response.trieNodes + it)
            }
        }
        return response
    }

    private fun registerEndPoint(request: RegisterRequest): RegisterResponse {
        val prefix: String = request.domain.dropLast(1)
        val symbol: Char = request.domain.last()
        val childCreationTime: Long = trieNodeService.getChildCreationTime(prefix, symbol)
        val registrationAttemptTimestamp = request.timestamp
        return if (childCreationTime > registrationAttemptTimestamp && trieNodeService.createNewChild(
                request.domain.dropLast(1), request.domain.last(),
                listOf(request.address), registrationAttemptTimestamp
            )
        ) {
            RegisterResponse(ResponseStatus.SUCCESS)
        } else {
            RegisterResponse(ResponseStatus.ALREADY_TAKEN)
        }
    }

    private fun registerBranch(request: RegisterRequest, level: Int, returnNodes: List<TrieNode>): RegisterResponse {
        if (level == MAX_LEVEL) {
            trieNodeService.createNewChild(
                request.domain.dropLast(1),
                request.domain.last(),
                listOf(request.address),
                deserializationService.getTimestamp(request)
            )
            return RegisterResponse(ResponseStatus.SUCCESS, null, returnNodes)
        }
        trieNodeService.createNewChild(
            request.domain.dropLast(MAX_LEVEL - level),
            request.domain[level + 1],
            listOf(machineService.getMachineAddress()),
            deserializationService.getTimestamp(request)
        )
        val prefix = request.domain.dropLast(MAX_LEVEL - level - 1)
        val trieNode = TrieNode(
            mapOf(), listOf(
                ReplicaNode(machineService.getMachineAddress(), DEFAULT_REPUTATION, ReplicaStatus.CHECKED),
            )
        )
        trieNodeService.saveTrieNode(prefix, trieNode)
        trieNodeService.addReplica(prefix, request.address)
        return registerBranch(request, level + 1, returnNodes + trieNode)
    }
}
