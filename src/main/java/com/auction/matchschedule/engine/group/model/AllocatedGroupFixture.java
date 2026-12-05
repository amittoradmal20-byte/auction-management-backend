package com.auction.matchschedule.engine.group.model;

import java.util.UUID;
import com.auction.matchschedule.engine.CalendarFixtureAllocator.AllocatedFixture;

/** Calendar allocation retaining the originating tournament group. */
public record AllocatedGroupFixture(UUID groupId, AllocatedFixture fixture) {
    // ==========================================
    // 1. CONSTRUCTOR VALIDATION
    // ==========================================
    public AllocatedGroupFixture {
        if (groupId == null || fixture == null || fixture.matchNumber() < 1
                || fixture.roundNumber() < 1 || fixture.groundNumber() < 1
                || fixture.homeTournamentTeamId() == null || fixture.awayTournamentTeamId() == null
                || fixture.homeTournamentTeamId().equals(fixture.awayTournamentTeamId())
                || fixture.matchDate() == null || fixture.startTime() == null
                || fixture.endTime() == null || !fixture.endTime().isAfter(fixture.startTime())) {
            throw new IllegalArgumentException("Invalid allocated group fixture.");
        }
    }
    // ==========================================
    // 2. FIXTURE IDENTITY
    // ==========================================
    public int matchNumber() { return fixture.matchNumber(); }
}
