package org.example.application.service.impl

import org.example.domain.TrieNode
import org.example.domain.service.TrieNodeService

class TrieNodeListService: TrieNodeService {

    private val trieNodeList: MutableMap<String, TrieNode> = mutableMapOf()

    override fun getTrieNode(prefix: String): TrieNode? = trieNodeList[prefix]

    override fun saveTrieNode(prefix: String, trieNode: TrieNode): Boolean =
        if(trieNodeList.contains(prefix)) false
        else {
            trieNodeList[prefix] = trieNode
            true
        }

    override fun createNewChild(
        prefix: String,
        symbol: Char,
        replicasAddresses: List<String>,
        timestamp: Long
    ): Boolean {
        TODO("Not yet implemented")
    }

    override fun addReplica(prefix: String, address: String) {
        TODO("Not yet implemented")
    }

    override fun isReplicationNecessary(trieNode: TrieNode): Boolean {
        TODO("Not yet implemented")
    }

    override fun getChildCreationTime(prefix: String, symbol: Char): Long {
        TODO("Not yet implemented")
    }
}