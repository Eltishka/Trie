package org.example.domain.event

import org.example.domain.TrieNode

data class NewReplicaTrieNodeEvent(val prefix: String, val node: TrieNode, val replicaAddress: String) : TrieNodeEvent()
