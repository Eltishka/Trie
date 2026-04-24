package org.example.domain

data class Reputation(val uptime: Double, val suspicious: Double, val availability: Double, val endPointCount: Int) {
    companion object {
        val DEFAULT_REPUTATION = Reputation(0.0, 0.0, 0.0, 0)
    }
}
