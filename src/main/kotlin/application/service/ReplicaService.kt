package org.example.application.service

interface ReplicaService {
    /**
     * Spy on new replica, sometimes redirects requests to verify answers and create initial reputation
     */
    fun handleNewReplicaCreation()
}