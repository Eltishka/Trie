package org.example.domain

data class TrieNode(val childrenMap: Map<Char, List<ChildNode>>, val replicas: List<ReplicaNode>) {

    companion object {
        const val MAX_LEVEL: Int = 7;
        const val DOMAIN_LENGTH: Int = 8
    }
}
