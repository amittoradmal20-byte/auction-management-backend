package com.auction.tournamentgroup.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import com.auction.tournamentgroup.entity.TournamentGroupTeam;
import com.auction.tournamentgroup.dto.response.TournamentGroupTeamResponse;
import com.auction.tournamentteam.entity.TournamentTeam;
import com.auction.tournamentgroup.dto.response.TournamentGroupEligibleTeamResponse;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TournamentGroupTeamMapper {

    // ==========================================
    // 1. ENTITY TO RESPONSE
    // ==========================================
    @Mapping(target = "configurationId", source = "configuration.id")
    @Mapping(target = "groupId", source = "group.id")
    @Mapping(target = "tournamentTeamId", source = "tournamentTeam.id")
    @Mapping(target = "teamId", source = "tournamentTeam.team.id")
    @Mapping(target = "teamName", source = "tournamentTeam.team.name")
    @Mapping(target = "teamShortName", source = "tournamentTeam.team.shortName")
    @Mapping(target = "teamLogoUrl", source = "tournamentTeam.team.logoUrl")
    @Mapping(target = "status", source = "tournamentTeam.status")
    TournamentGroupTeamResponse toResponse(TournamentGroupTeam entity);

    // ==========================================
    // 2. LIST MAPPING
    // ==========================================
    List<TournamentGroupTeamResponse> toResponseList(List<TournamentGroupTeam> entities);

    // ==========================================
    // 3. ELIGIBLE TEAM RESPONSE
    // ==========================================
    @Mapping(target = "tournamentTeamId", source = "id")
    @Mapping(target = "teamId", source = "team.id")
    @Mapping(target = "teamName", source = "team.name")
    @Mapping(target = "teamShortName", source = "team.shortName")
    @Mapping(target = "teamLogoUrl", source = "team.logoUrl")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "groupId", ignore = true)
    @Mapping(target = "groupName", ignore = true)
    @Mapping(target = "allocated", ignore = true)
    TournamentGroupEligibleTeamResponse toEligibleTeamResponse(TournamentTeam entity);

    List<TournamentGroupEligibleTeamResponse> toEligibleTeamResponseList(List<TournamentTeam> entities);
}
