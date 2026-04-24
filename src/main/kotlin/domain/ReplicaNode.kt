package org.example.domain

data class ReplicaNode(val address: String, val reputation: Reputation, val status: ReplicaStatus = ReplicaStatus.CHECKED)
