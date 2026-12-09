
package com.auction.matchschedule.service;

import java.util.List;
import java.util.UUID;

import com.auction.matchschedule.dto.request.FixturePreferenceRequest;
import com.auction.matchschedule.dto.response.FixturePreferenceResponse;

public interface MatchScheduleFixturePreferenceService {

    // ==========================================
    // 1. CREATE FIXTURE PREFERENCE
    // ==========================================

    FixturePreferenceResponse createPreference(
            UUID scheduleId,
            FixturePreferenceRequest request
    );

    // ==========================================
    // 2. UPDATE FIXTURE PREFERENCE
    // ==========================================

    FixturePreferenceResponse updatePreference(
            UUID scheduleId,
            UUID preferenceId,
            FixturePreferenceRequest request
    );

    // ==========================================
    // 3. GET FIXTURE PREFERENCE
    // ==========================================

    FixturePreferenceResponse getPreference(
            UUID scheduleId,
            UUID preferenceId
    );

    // ==========================================
    // 4. GET ALL FIXTURE PREFERENCES
    // ==========================================

    List<FixturePreferenceResponse> getPreferences(
            UUID scheduleId
    );

    // ==========================================
    // 5. DELETE FIXTURE PREFERENCE
    // ==========================================

    void deletePreference(
            UUID scheduleId,
            UUID preferenceId
    );

    // ==========================================
    // 6. LOAD SAVED GENERATION PREFERENCES
    // ==========================================

    List<FixturePreferenceRequest> loadGenerationPreferences(
            UUID scheduleId
    );
}