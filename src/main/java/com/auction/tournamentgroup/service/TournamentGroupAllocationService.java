package com.auction.tournamentgroup.service;

import java.util.List;
import java.util.UUID;

import com.auction.tournamentgroup.dto.request.TournamentGroupAllocationRequest;
import com.auction.tournamentgroup.dto.response.TournamentGroupAllocationResponse;
import com.auction.tournamentgroup.dto.response.TournamentGroupEligibleTeamResponse;
import com.auction.tournamentgroup.dto.request.TournamentGroupRandomAllocationConfirmRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupRandomAllocationPreviewRequest;
import com.auction.tournamentgroup.dto.response.TournamentGroupRandomAllocationPreviewResponse;

/** Service contract for TournamentGroupAllocation. */
public interface TournamentGroupAllocationService {

    // ==========================================
    // 1. ALLOCATION RETRIEVAL
    // ==========================================
    List<TournamentGroupEligibleTeamResponse> getEligibleTeams(UUID configurationId);

    List<TournamentGroupEligibleTeamResponse> getUnallocatedTeams(UUID configurationId);

    TournamentGroupAllocationResponse getAllocation(UUID configurationId);


    // ==========================================
    // 2. MANUAL ALLOCATION
    // ==========================================
    TournamentGroupAllocationResponse saveManualAllocation(UUID configurationId,
            TournamentGroupAllocationRequest request);


    // ==========================================
    // 3. RANDOM ALLOCATION
    // ==========================================
    /** Generate a read-only preview without persisting allocations. */
    TournamentGroupRandomAllocationPreviewResponse previewRandomAllocation(UUID configurationId,
            TournamentGroupRandomAllocationPreviewRequest request);

    /** Verify the preview against the current roster and version before saving. */
    TournamentGroupAllocationResponse confirmRandomAllocation(UUID configurationId,
            TournamentGroupRandomAllocationConfirmRequest request);

}
