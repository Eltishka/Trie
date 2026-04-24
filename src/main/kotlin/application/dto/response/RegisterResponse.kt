package org.example.application.dto.response

import org.example.domain.TrieNode

data class RegisterResponse(
    override val status: ResponseStatus,
    val address: String? = null,
    val trieNodes: List<TrieNode> = listOf()
) : Response(status)
