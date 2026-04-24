package org.example.application.service.replica

import org.example.domain.TrieNode

interface ReplicaAddressSelector {
    fun selectReplicasFor(trieNode: TrieNode): List<String>
}