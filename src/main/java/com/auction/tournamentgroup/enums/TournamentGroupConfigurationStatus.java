package com.auction.tournamentgroup.enums;

/**
 * Represents the lifecycle of a tournament group configuration.
 * Lifecycle transitions are enforced by the service layer.
 */
public enum TournamentGroupConfigurationStatus {

    // ==========================================
    // 1. DRAFT - EDITABLE CONFIGURATION
    // ==========================================
    DRAFT,

    // ==========================================
    // 2. READY - VALIDATED CONFIGURATION
    // ==========================================
    READY,

    // ==========================================
    // 3. LOCKED - PROTECTED CONFIGURATION
    // ==========================================
    LOCKED
}