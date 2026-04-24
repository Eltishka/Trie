package org.example.application.service.event

import org.example.domain.event.TrieNodeEvent

interface TrieNodeEventListener {
    fun consume(trieNodeEvent: TrieNodeEvent)
}