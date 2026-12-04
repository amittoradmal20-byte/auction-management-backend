package com.auction.tournamentgroup.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.auction.tournamentgroup.dto.request.TournamentGroupCreateRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupUpdateRequest;
import com.auction.tournamentgroup.dto.response.TournamentGroupResponse;
import com.auction.tournamentgroup.service.TournamentGroupService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/tournament-group-configurations/{configurationId}/groups")
public class TournamentGroupController {

    private final TournamentGroupService groupService;

    // ==========================================
    // 1. CONSTRUCTOR
    // ==========================================

    public TournamentGroupController(TournamentGroupService groupService) {
        this.groupService = groupService;
    }

    // ==========================================
    // 2. CREATE GROUP
    // ==========================================

    @PostMapping
    public ResponseEntity<TournamentGroupResponse> createGroup(
            @PathVariable("configurationId") UUID configurationId,
            @Valid @RequestBody TournamentGroupCreateRequest request) {

        TournamentGroupResponse response =
                groupService.createGroup(configurationId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ==========================================
    // 3. GET GROUPS BY CONFIGURATION
    // ==========================================

    @GetMapping
    public ResponseEntity<List<TournamentGroupResponse>> getGroups(
            @PathVariable("configurationId") UUID configurationId) {

        return ResponseEntity.ok(groupService.getGroups(configurationId));
    }

    // ==========================================
    // 4. GET GROUP BY ID
    // ==========================================

    @GetMapping("/{groupId}")
    public ResponseEntity<TournamentGroupResponse> getGroup(
            @PathVariable("configurationId") UUID configurationId,
            @PathVariable("groupId") UUID groupId) {

        return ResponseEntity.ok(groupService.getGroup(configurationId, groupId));
    }

    // ==========================================
    // 5. UPDATE GROUP
    // ==========================================

    @PutMapping("/{groupId}")
    public ResponseEntity<TournamentGroupResponse> updateGroup(
            @PathVariable("configurationId") UUID configurationId,
            @PathVariable("groupId") UUID groupId,
            @Valid @RequestBody TournamentGroupUpdateRequest request) {

        return ResponseEntity.ok(
                groupService.updateGroup(configurationId, groupId, request));
    }

    // ==========================================
    // 6. DELETE GROUP
    // ==========================================

    @DeleteMapping("/{groupId}")
    public ResponseEntity<Void> deleteGroup(
            @PathVariable("configurationId") UUID configurationId,
            @PathVariable("groupId") UUID groupId,
            @RequestParam("expectedVersion") Long expectedVersion) {

        groupService.deleteGroup(configurationId, groupId, expectedVersion);

        return ResponseEntity.noContent().build();
    }
}
