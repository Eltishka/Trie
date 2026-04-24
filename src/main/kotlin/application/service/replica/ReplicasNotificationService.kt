package org.example.application.service.replica

import org.example.application.dto.request.Request
import org.example.application.dto.request.replica.NewChildNotificationRequest
import org.example.application.dto.request.replica.NewChildReplicaNotificationRequest
import org.example.application.dto.request.replica.NewDomainNotificationRequest
import org.example.application.dto.request.replica.NewReplicaNotificationRequest
import org.example.application.service.ForwardService
import org.example.application.service.event.TrieNodeEventListener
import org.example.domain.TrieNode
import org.example.domain.event.*

class ReplicasNotificationService(
    private val replicaAddressSelector: ReplicaAddressSelector, private val forwardService: ForwardService
) : TrieNodeEventListener {
    override fun consume(trieNodeEvent: TrieNodeEvent) {
        when (trieNodeEvent) {
            is NewChildTrieNodeEvent -> processNewChildEvent(trieNodeEvent)
            is NewDomainTrieNodeEvent -> processNewDomainEvent(trieNodeEvent)
            is NewReplicaTrieNodeEvent -> processNewReplicaEvent(trieNodeEvent)
            is NewChildReplicaTrieNodeEvent -> processNewChildReplicaEvent(trieNodeEvent)
        }
    }

    private fun processNewChildEvent(event: NewChildTrieNodeEvent) {
        val replicas: List<String> = event.trieNode.replicas.map { it.address }
        val request: Request = NewChildNotificationRequest(null, event.prefix, replicas, event.prove)
        notifyReplicasOf(event.trieNode, request)
    }

    private fun processNewDomainEvent(event: NewDomainTrieNodeEvent) {
        val request: Request = NewDomainNotificationRequest(event.domain, event.address, event.prove, null)
        notifyReplicasOf(event.parentNode, request)
    }

    private fun processNewReplicaEvent(event: NewReplicaTrieNodeEvent) {
        val request: Request = NewReplicaNotificationRequest(event.prefix, event.replicaAddress)
        notifyReplicasOf(event.node, request)
    }

    private fun processNewChildReplicaEvent(event: NewChildReplicaTrieNodeEvent) {
        val request: Request = NewChildReplicaNotificationRequest(event.prefix, event.symbol, event.childReplicaAddress)
        notifyReplicasOf(event.node, request)
    }

    private fun notifyReplicasOf(trieNode: TrieNode, request: Request) =
        replicaAddressSelector.selectReplicasFor(trieNode).forEach {
            forwardService.forwardToNotify(it, request)
        }

}