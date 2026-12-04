package com.auction.tournamentgroup.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import com.auction.tournamentgroup.entity.TournamentGroupConfiguration;
import com.auction.tournamentgroup.dto.response.TournamentGroupConfigurationResponse;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TournamentGroupConfigurationMapper {

    // ==========================================
    // 1. ENTITY TO RESPONSE
    // ==========================================
    @Mapping(target = "tournamentId", source = "tournament.id")
    @Mapping(target = "tournamentName", source = "tournament.name")
    @Mapping(target = "totalGroups", ignore = true)
    @Mapping(target = "totalEligibleTeams", ignore = true)
    @Mapping(target = "totalAllocatedTeams", ignore = true)
    @Mapping(target = "totalUnallocatedTeams", ignore = true)
    @Mapping(target = "groups", ignore = true)
    TournamentGroupConfigurationResponse toResponse(TournamentGroupConfiguration entity);

    // ==========================================
    // 2. LIST MAPPING
    // ==========================================
    List<TournamentGroupConfigurationResponse> toResponseList(List<TournamentGroupConfiguration> entities);
}
