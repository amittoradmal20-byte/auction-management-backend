package com.auction.tournamentgroup.service;

import java.util.List;
import java.util.UUID;

import com.auction.tournamentgroup.dto.request.TournamentGroupCreateRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupUpdateRequest;
import com.auction.tournamentgroup.dto.response.TournamentGroupResponse;

/** Service contract for TournamentGroup. */
public interface TournamentGroupService {

    // ==========================================
    // 1. GROUP CRUD
    // ==========================================
    TournamentGroupResponse createGroup(UUID configurationId,
            TournamentGroupCreateRequest request);

    List<TournamentGroupResponse> getGroups(UUID configurationId);

    TournamentGroupResponse getGroup(UUID configurationId,
            UUID groupId);

    TournamentGroupResponse updateGroup(UUID configurationId,
            UUID groupId,
            TournamentGroupUpdateRequest request);

    /** Delete only after checking the expected configuration version. */
    void deleteGroup(UUID configurationId,
            UUID groupId,
            Long expectedVersion);

}
