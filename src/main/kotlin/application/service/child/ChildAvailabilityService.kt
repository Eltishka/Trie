package org.example.application.service.child

import org.example.domain.ChildNode
import org.example.domain.TrieNode

interface ChildAvailabilityService {
    fun punish(symbol: Char, trieNode: TrieNode, child: ChildNode)
}