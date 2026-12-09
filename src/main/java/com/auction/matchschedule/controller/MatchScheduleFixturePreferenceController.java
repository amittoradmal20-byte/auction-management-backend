
package com.auction.matchschedule.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.auction.matchschedule.dto.request.FixturePreferenceRequest;
import com.auction.matchschedule.dto.response.FixturePreferenceResponse;
import com.auction.matchschedule.service.MatchScheduleFixturePreferenceService;

import jakarta.validation.Valid;

@RestController
@RequestMapping(
        "/api/v1/match-schedules/{scheduleId}/fixture-preferences"
)
public class MatchScheduleFixturePreferenceController {

    // ==========================================
    // 1. DEPENDENCIES
    // ==========================================

    private final MatchScheduleFixturePreferenceService
            fixturePreferenceService;

    // ==========================================
    // 2. CONSTRUCTOR
    // ==========================================

    public MatchScheduleFixturePreferenceController(
            MatchScheduleFixturePreferenceService
                    fixturePreferenceService) {

        this.fixturePreferenceService =
                fixturePreferenceService;
    }

    // ==========================================
    // 3. CREATE FIXTURE PREFERENCE
    // ==========================================

    @PostMapping
    public ResponseEntity<FixturePreferenceResponse>
            createPreference(

                    @PathVariable("scheduleId")
                    UUID scheduleId,

                    @Valid
                    @RequestBody
                    FixturePreferenceRequest request) {

        FixturePreferenceResponse response =
                fixturePreferenceService.createPreference(
                        scheduleId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // ==========================================
    // 4. GET ALL FIXTURE PREFERENCES
    // ==========================================

    @GetMapping
    public ResponseEntity<List<FixturePreferenceResponse>>
            getPreferences(

                    @PathVariable("scheduleId")
                    UUID scheduleId) {

        List<FixturePreferenceResponse> response =
                fixturePreferenceService.getPreferences(
                        scheduleId
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 5. GET FIXTURE PREFERENCE BY ID
    // ==========================================

    @GetMapping("/{preferenceId}")
    public ResponseEntity<FixturePreferenceResponse>
            getPreference(

                    @PathVariable("scheduleId")
                    UUID scheduleId,

                    @PathVariable("preferenceId")
                    UUID preferenceId) {

        FixturePreferenceResponse response =
                fixturePreferenceService.getPreference(
                        scheduleId,
                        preferenceId
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 6. UPDATE FIXTURE PREFERENCE
    // ==========================================

    @PutMapping("/{preferenceId}")
    public ResponseEntity<FixturePreferenceResponse>
            updatePreference(

                    @PathVariable("scheduleId")
                    UUID scheduleId,

                    @PathVariable("preferenceId")
                    UUID preferenceId,

                    @Valid
                    @RequestBody
                    FixturePreferenceRequest request) {

        FixturePreferenceResponse response =
                fixturePreferenceService.updatePreference(
                        scheduleId,
                        preferenceId,
                        request
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 7. DELETE FIXTURE PREFERENCE
    // ==========================================

    @DeleteMapping("/{preferenceId}")
    public ResponseEntity<Void> deletePreference(

            @PathVariable("scheduleId")
            UUID scheduleId,

            @PathVariable("preferenceId")
            UUID preferenceId) {

        fixturePreferenceService.deletePreference(
                scheduleId,
                preferenceId
        );

        return ResponseEntity.noContent().build();
    }
}
