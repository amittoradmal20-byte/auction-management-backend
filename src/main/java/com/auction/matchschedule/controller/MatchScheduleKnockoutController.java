package com.auction.matchschedule.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.auction.matchschedule.dto.request.*;
import com.auction.matchschedule.dto.response.*;
import com.auction.matchschedule.service.MatchScheduleKnockoutService;

@RestController
@RequestMapping("/api/v1/match-schedules/{scheduleId}/knockout")
public class MatchScheduleKnockoutController {

    // ==========================================
    // 1. DEPENDENCY AND CONSTRUCTOR
    // ==========================================
    private final MatchScheduleKnockoutService knockoutService;

    public MatchScheduleKnockoutController(MatchScheduleKnockoutService knockoutService) {
        this.knockoutService = knockoutService;
    }

    // ==========================================
    // 2. GET CONFIGURATION
    // ==========================================
    @GetMapping("/configuration")
    public ResponseEntity<MatchScheduleKnockoutConfigResponse> getConfiguration(
            @PathVariable("scheduleId") UUID scheduleId) {
        return ResponseEntity.ok(knockoutService.getConfiguration(scheduleId));
    }

    // ==========================================
    // 3. GET QUALIFIERS
    // ==========================================
    @GetMapping("/qualifiers")
    public ResponseEntity<KnockoutQualificationResponse> getQualifiers(
            @PathVariable("scheduleId") UUID scheduleId) {
        return ResponseEntity.ok(knockoutService.getQualifiers(scheduleId));
    }

    // ==========================================
    // 4. GET MAPPINGS
    // ==========================================
    @GetMapping("/mappings")
    public ResponseEntity<KnockoutMappingResponse> getMappings(
            @PathVariable("scheduleId") UUID scheduleId) {
        return ResponseEntity.ok(knockoutService.getMappings(scheduleId));
    }

    // ==========================================
    // 5. SAVE MANUAL MAPPING
    // ==========================================
    @PutMapping("/mappings/manual")
    public ResponseEntity<KnockoutMappingResponse> saveManualMapping(
            @PathVariable("scheduleId") UUID scheduleId,
            @Valid @RequestBody KnockoutManualMappingRequest request) {
        return ResponseEntity.ok(knockoutService.saveManualMapping(scheduleId, request));
    }

    // ==========================================
    // 6. PREVIEW RANDOM MAPPING
    // ==========================================
    @PostMapping("/mappings/random/preview")
    public ResponseEntity<KnockoutMappingResponse> previewRandomMapping(
            @PathVariable("scheduleId") UUID scheduleId,
            @Valid @RequestBody KnockoutRandomPreviewRequest request) {
        return ResponseEntity.ok(knockoutService.previewRandomMapping(scheduleId, request));
    }

    // ==========================================
    // 7. CONFIRM RANDOM MAPPING
    // ==========================================
    @PostMapping("/mappings/random/confirm")
    public ResponseEntity<KnockoutMappingResponse> confirmRandomMapping(
            @PathVariable("scheduleId") UUID scheduleId,
            @Valid @RequestBody KnockoutRandomConfirmRequest request) {
        return ResponseEntity.ok(knockoutService.confirmRandomMapping(scheduleId, request));
    }

    // ==========================================
    // 8. CONFIRM MAPPING
    // ==========================================
    @PostMapping("/mappings/confirm")
    public ResponseEntity<KnockoutMappingResponse> confirmMapping(
            @PathVariable("scheduleId") UUID scheduleId,
            @Valid @RequestBody KnockoutMappingConfirmRequest request) {
        return ResponseEntity.ok(knockoutService.confirmMapping(scheduleId, request));
    }

    // ==========================================
    // 9. GET BRACKET
    // ==========================================
    @GetMapping("/bracket")
    public ResponseEntity<DynamicKnockoutBracketResponse> getBracket(
            @PathVariable("scheduleId") UUID scheduleId) {
        return ResponseEntity.ok(knockoutService.getBracket(scheduleId));
    }
}
