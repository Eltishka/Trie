package org.example.application.service.child

import org.example.domain.ChildNode
import org.example.domain.TrieNode

interface ChildAddressSelector {
    fun selectChild(trieNode: TrieNode, symbol: Char): ChildNode?
}