package com.shahi.swipr.domain.model

data class SessionStats(
    val totalDiscovered: Int = 0,
    val reviewed: Int = 0,
    val kept: Int = 0,
    val pendingDelete: Int = 0,
    val remaining: Int = 0
) {
    val progressFraction: Float
        get() = if (totalDiscovered <= 0) 0f else (reviewed.toFloat() / totalDiscovered.toFloat()).coerceIn(0f, 1f)
}

sealed interface DeletionOutcome {
    data class DeletedAll(val count: Int, val freedBytes: Long) : DeletionOutcome
    data class PartialSuccess(
        val deletedCount: Int,
        val remainingCount: Int,
        val freedBytes: Long
    ) : DeletionOutcome
    data object Cancelled : DeletionOutcome
    data class Failed(val message: String) : DeletionOutcome
}
