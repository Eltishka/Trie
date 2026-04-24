package org.example.domain.service

import org.example.domain.TrieNode

interface TrieNodeService {
    fun getTrieNode(prefix: String): TrieNode?
    fun saveTrieNode(prefix: String, trieNode: TrieNode): Boolean
    fun createNewChild(prefix: String, symbol: Char, replicasAddresses: List<String>, timestamp: Long): Boolean
    fun addReplica(prefix: String, address: String)
    fun isReplicationNecessary(trieNode: TrieNode): Boolean
    fun getChildCreationTime(prefix: String, symbol: Char): Long
}