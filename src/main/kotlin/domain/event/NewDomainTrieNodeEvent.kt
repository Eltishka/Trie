package org.example.domain.event

import org.example.domain.TrieNode

data class NewDomainTrieNodeEvent(val parentNode: TrieNode, val domain: String, val address: String, val prove: String) : TrieNodeEvent()
