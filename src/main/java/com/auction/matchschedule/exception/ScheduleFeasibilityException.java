package com.auction.matchschedule.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// ==========================================
// 1. EXPECTED SCHEDULING FEASIBILITY FAILURE
// ==========================================

public class ScheduleFeasibilityException
        extends ResponseStatusException {

    private static final long serialVersionUID = 1L;

    public ScheduleFeasibilityException(String message) {

        super(
                HttpStatus.UNPROCESSABLE_ENTITY,
                message
        );
    }
}