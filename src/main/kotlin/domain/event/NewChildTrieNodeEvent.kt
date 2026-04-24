package org.example.domain.event

import org.example.domain.TrieNode

data class NewChildTrieNodeEvent(val prefix: String, val trieNode: TrieNode, val prove: String) : TrieNodeEvent()
