package com.auction.tournamentgroup.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.auction.tournamentgroup.dto.request.TournamentGroupAllocationRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupRandomAllocationPreviewRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupRandomAllocationConfirmRequest;
import com.auction.tournamentgroup.dto.response.TournamentGroupAllocationResponse;
import com.auction.tournamentgroup.dto.response.TournamentGroupEligibleTeamResponse;
import com.auction.tournamentgroup.dto.response.TournamentGroupRandomAllocationPreviewResponse;
import com.auction.tournamentgroup.service.TournamentGroupAllocationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/tournament-group-configurations/{configurationId}")
public class TournamentGroupAllocationController {

    private final TournamentGroupAllocationService allocationService;

    // ==========================================
    // 1. CONSTRUCTOR
    // ==========================================

    public TournamentGroupAllocationController(
            TournamentGroupAllocationService allocationService) {

        this.allocationService = allocationService;
    }

    // ==========================================
    // 2. GET ELIGIBLE TEAMS
    // ==========================================

    @GetMapping("/eligible-teams")
    public ResponseEntity<List<TournamentGroupEligibleTeamResponse>>
            getEligibleTeams(
            @PathVariable("configurationId") UUID configurationId) {

        return ResponseEntity.ok(
                allocationService.getEligibleTeams(configurationId));
    }

    // ==========================================
    // 3. GET UNALLOCATED TEAMS
    // ==========================================

    @GetMapping("/unallocated-teams")
    public ResponseEntity<List<TournamentGroupEligibleTeamResponse>>
            getUnallocatedTeams(
            @PathVariable("configurationId") UUID configurationId) {

        return ResponseEntity.ok(
                allocationService.getUnallocatedTeams(configurationId));
    }

    // ==========================================
    // 4. GET ALLOCATION
    // ==========================================

    @GetMapping("/allocations")
    public ResponseEntity<TournamentGroupAllocationResponse>
            getAllocation(
            @PathVariable("configurationId") UUID configurationId) {

        return ResponseEntity.ok(
                allocationService.getAllocation(configurationId));
    }

    // ==========================================
    // 5. SAVE MANUAL ALLOCATION
    // ==========================================

    @PutMapping("/allocations")
    public ResponseEntity<TournamentGroupAllocationResponse>
            saveManualAllocation(
            @PathVariable("configurationId") UUID configurationId,
            @Valid @RequestBody TournamentGroupAllocationRequest request) {

        return ResponseEntity.ok(
                allocationService.saveManualAllocation(configurationId, request));
    }

    // ==========================================
    // 6. PREVIEW RANDOM ALLOCATION
    // ==========================================

    @PostMapping("/allocations/random/preview")
    public ResponseEntity<TournamentGroupRandomAllocationPreviewResponse>
            previewRandomAllocation(
            @PathVariable("configurationId") UUID configurationId,
            @Valid @RequestBody TournamentGroupRandomAllocationPreviewRequest request) {

        return ResponseEntity.ok(
                allocationService.previewRandomAllocation(configurationId, request));
    }

    // ==========================================
    // 7. CONFIRM RANDOM ALLOCATION
    // ==========================================

    @PostMapping("/allocations/random/confirm")
    public ResponseEntity<TournamentGroupAllocationResponse>
            confirmRandomAllocation(
            @PathVariable("configurationId") UUID configurationId,
            @Valid @RequestBody TournamentGroupRandomAllocationConfirmRequest request) {

        return ResponseEntity.ok(
                allocationService.confirmRandomAllocation(configurationId, request));
    }
}
