package com.auction.matchschedule.enums;

/** Represents the lifecycle status of an individual scheduled cricket match. */
public enum MatchFixtureStatus {

    // ==========================================
    // 1. INITIAL MATCH STATUS
    // ==========================================
    SCHEDULED,

    // ==========================================
    // 2. ACTIVE MATCH STATUS
    // ==========================================
    IN_PROGRESS,

    // ==========================================
    // 3. COMPLETED MATCH STATUS
    // ==========================================
    COMPLETED,

    // ==========================================
    // 4. EXCEPTIONAL MATCH STATUSES
    // ==========================================
    POSTPONED,
    CANCELLED,
    ABANDONED;

    // ==========================================
    // 5. STATUS CHECKS
    // ==========================================
    public boolean isScheduled() { return this == SCHEDULED; }
    public boolean isInProgress() { return this == IN_PROGRESS; }
    public boolean isCompleted() { return this == COMPLETED; }
    public boolean isPostponed() { return this == POSTPONED; }
    public boolean isCancelled() { return this == CANCELLED; }
    public boolean isAbandoned() { return this == ABANDONED; }

    // ==========================================
    // 6. TERMINAL STATUS CHECK
    // ==========================================
    // Terminal does not imply a finalized qualification outcome.
    public boolean isTerminal() {
        return this == COMPLETED || this == CANCELLED || this == ABANDONED;
    }
}
