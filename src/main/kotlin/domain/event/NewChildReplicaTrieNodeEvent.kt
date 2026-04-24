package org.example.domain.event

import org.example.domain.TrieNode

data class NewChildReplicaTrieNodeEvent(val node: TrieNode, val prefix: String, val symbol: Char, val childReplicaAddress: String) :
    TrieNodeEvent()
