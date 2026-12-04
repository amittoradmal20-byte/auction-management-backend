package com.auction.tournamentgroup.service;

import java.util.List;
import java.util.UUID;

import com.auction.tournamentgroup.dto.request.TournamentGroupConfigurationCreateRequest;
import com.auction.tournamentgroup.dto.response.TournamentGroupConfigurationResponse;
import com.auction.tournamentgroup.dto.request.TournamentGroupConfigurationUpdateRequest;
import com.auction.tournamentgroup.dto.response.TournamentGroupValidationResponse;
import com.auction.tournamentgroup.dto.request.TournamentGroupVersionRequest;

/** Service contract for TournamentGroupConfiguration. */
public interface TournamentGroupConfigurationService {

    // ==========================================
    // 1. CONFIGURATION CRUD
    // ==========================================
    TournamentGroupConfigurationResponse createConfiguration(TournamentGroupConfigurationCreateRequest request);

    TournamentGroupConfigurationResponse getConfiguration(UUID configurationId);

    List<TournamentGroupConfigurationResponse> getConfigurationsByTournament(UUID tournamentId);

    TournamentGroupConfigurationResponse updateConfiguration(UUID configurationId,
            TournamentGroupConfigurationUpdateRequest request);

    /** Delete only after checking the expected configuration version. */
    void deleteConfiguration(UUID configurationId,
            Long expectedVersion);


    // ==========================================
    // 2. CONFIGURATION LIFECYCLE
    // ==========================================
    TournamentGroupValidationResponse validateConfiguration(UUID configurationId,
            TournamentGroupVersionRequest request);

    TournamentGroupConfigurationResponse reopenConfiguration(UUID configurationId,
            TournamentGroupVersionRequest request);

}
