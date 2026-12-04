package com.auction.tournamentgroup.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.auction.tournamentgroup.dto.request.TournamentGroupConfigurationCreateRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupConfigurationUpdateRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupVersionRequest;
import com.auction.tournamentgroup.dto.response.TournamentGroupConfigurationResponse;
import com.auction.tournamentgroup.dto.response.TournamentGroupValidationResponse;
import com.auction.tournamentgroup.service.TournamentGroupConfigurationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/tournament-group-configurations")
public class TournamentGroupConfigurationController {

    private final TournamentGroupConfigurationService configurationService;

    // ==========================================
    // 1. CONSTRUCTOR
    // ==========================================

    public TournamentGroupConfigurationController(
            TournamentGroupConfigurationService configurationService) {

        this.configurationService = configurationService;
    }

    // ==========================================
    // 2. CREATE CONFIGURATION
    // ==========================================

    @PostMapping
    public ResponseEntity<TournamentGroupConfigurationResponse> createConfiguration(
            @Valid @RequestBody TournamentGroupConfigurationCreateRequest request) {

        TournamentGroupConfigurationResponse response =
                configurationService.createConfiguration(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ==========================================
    // 3. GET CONFIGURATION BY ID
    // ==========================================

    @GetMapping("/{configurationId}")
    public ResponseEntity<TournamentGroupConfigurationResponse> getConfiguration(
            @PathVariable("configurationId") UUID configurationId) {

        return ResponseEntity.ok(
                configurationService.getConfiguration(configurationId));
    }

    // ==========================================
    // 4. GET CONFIGURATIONS BY TOURNAMENT
    // ==========================================

    @GetMapping("/tournament/{tournamentId}")
    public ResponseEntity<List<TournamentGroupConfigurationResponse>> getConfigurationsByTournament(
            @PathVariable("tournamentId") UUID tournamentId) {

        return ResponseEntity.ok(
                configurationService.getConfigurationsByTournament(tournamentId));
    }

    // ==========================================
    // 5. UPDATE CONFIGURATION
    // ==========================================

    @PutMapping("/{configurationId}")
    public ResponseEntity<TournamentGroupConfigurationResponse> updateConfiguration(
            @PathVariable("configurationId") UUID configurationId,
            @Valid @RequestBody TournamentGroupConfigurationUpdateRequest request) {

        return ResponseEntity.ok(
                configurationService.updateConfiguration(configurationId, request));
    }

    // ==========================================
    // 6. DELETE CONFIGURATION
    // ==========================================

    @DeleteMapping("/{configurationId}")
    public ResponseEntity<Void> deleteConfiguration(
            @PathVariable("configurationId") UUID configurationId,
            @RequestParam("expectedVersion") Long expectedVersion) {

        configurationService.deleteConfiguration(configurationId, expectedVersion);

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // 7. VALIDATE CONFIGURATION
    // ==========================================

    @PostMapping("/{configurationId}/validate")
    public ResponseEntity<TournamentGroupValidationResponse> validateConfiguration(
            @PathVariable("configurationId") UUID configurationId,
            @Valid @RequestBody TournamentGroupVersionRequest request) {

        return ResponseEntity.ok(
                configurationService.validateConfiguration(configurationId, request));
    }

    // ==========================================
    // 8. REOPEN CONFIGURATION
    // ==========================================

    @PostMapping("/{configurationId}/reopen")
    public ResponseEntity<TournamentGroupConfigurationResponse> reopenConfiguration(
            @PathVariable("configurationId") UUID configurationId,
            @Valid @RequestBody TournamentGroupVersionRequest request) {

        return ResponseEntity.ok(
                configurationService.reopenConfiguration(configurationId, request));
    }
}
