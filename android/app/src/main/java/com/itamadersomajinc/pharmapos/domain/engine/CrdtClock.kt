package com.itamadersomajinc.pharmapos.domain.engine

/** Hybrid Logical Clock used for offline CRDT ordering (same format as the TS engine). */
class HybridLogicalClock(
    val nodeId: String,
    private val nowMillis: () -> Long = { System.currentTimeMillis() }
) {
    private var lastPhysicalTime: Long = 0
    private var logicalCounter: Long = 0

    @Synchronized
    fun now(): String {
        val physical = nowMillis()
        if (physical > lastPhysicalTime) {
            lastPhysicalTime = physical
            logicalCounter = 0
        } else {
            logicalCounter += 1
        }
        return "${lastPhysicalTime.toString(36)}-${logicalCounter.toString(36)}-$nodeId"
    }

    @Synchronized
    fun update(remoteHlc: String): String {
        val parts = remoteHlc.split("-")
        if (parts.size >= 2) {
            val remotePhysical = parts[0].toLongOrNull(36) ?: 0
            val remoteCounter = parts[1].toLongOrNull(36) ?: 0
            val physical = nowMillis()
            when {
                physical > lastPhysicalTime && physical > remotePhysical -> {
                    lastPhysicalTime = physical
                    logicalCounter = 0
                }
                lastPhysicalTime == remotePhysical -> {
                    logicalCounter = maxOf(logicalCounter, remoteCounter) + 1
                }
                remotePhysical > lastPhysicalTime -> {
                    lastPhysicalTime = remotePhysical
                    logicalCounter = remoteCounter + 1
                }
                else -> logicalCounter += 1
            }
        }
        return now()
    }
}
