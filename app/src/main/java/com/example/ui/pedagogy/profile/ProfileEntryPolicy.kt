package com.example.ui.pedagogy.profile

/** Local host proposal only. Resolve AFTER registration and an authenticated owner-scoped read. */
enum class ProfileDestination { CLASSIC, P1_E1, HOME, HOLD }

data class ProfileEntry(
    val legacyInProgress: Boolean,
    val legacyCompleted: Boolean,
    val p1InProgress: Boolean,
    val p1Completed: Boolean,
    val retakeRequested: Boolean = false,
    val newP1Enabled: Boolean = false,
    val compatibleRead: Boolean = true,
    val p1ReaderAvailable: Boolean = true
) {
    /** Never fabricate a classic analysis or change a synchronized testCompleted flag. */
    fun destination(): ProfileDestination = when {
        !compatibleRead || (legacyInProgress && p1InProgress) -> ProfileDestination.HOLD
        legacyInProgress -> ProfileDestination.CLASSIC
        p1InProgress && !p1ReaderAvailable -> ProfileDestination.HOLD
        p1InProgress -> ProfileDestination.P1_E1
        (legacyCompleted || p1Completed) && !retakeRequested -> ProfileDestination.HOME
        newP1Enabled && p1ReaderAvailable -> ProfileDestination.P1_E1
        else -> ProfileDestination.CLASSIC
    }
}
