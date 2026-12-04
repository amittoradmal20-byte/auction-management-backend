package com.auction.tournamentgroup.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import com.auction.tournamentgroup.entity.TournamentGroup;
import com.auction.tournamentgroup.dto.response.TournamentGroupResponse;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TournamentGroupMapper {

    // ==========================================
    // 1. ENTITY TO RESPONSE
    // ==========================================
    @Mapping(target = "configurationId", source = "configuration.id")
    @Mapping(target = "totalTeams", ignore = true)
    @Mapping(target = "teams", ignore = true)
    TournamentGroupResponse toResponse(TournamentGroup entity);

    // ==========================================
    // 2. LIST MAPPING
    // ==========================================
    List<TournamentGroupResponse> toResponseList(List<TournamentGroup> entities);
}
