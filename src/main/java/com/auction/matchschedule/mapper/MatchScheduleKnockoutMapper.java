package com.auction.matchschedule.mapper;
import java.util.List;
import org.springframework.stereotype.Component;
import com.auction.matchschedule.dto.response.*;
import com.auction.matchschedule.entity.MatchScheduleKnockoutConfig;
import com.auction.matchschedule.engine.knockout.model.*;
@Component
public class MatchScheduleKnockoutMapper {
    // 1. CONFIGURATION
    public MatchScheduleKnockoutConfigResponse configuration(MatchScheduleKnockoutConfig c) {
        var r = new MatchScheduleKnockoutConfigResponse();
        r.setId(c.getId());
        r.setMappingMethod(c.getMappingMethod());
        r.setMappingTiming(c.getMappingTiming());
        r.setMappingStatus(c.getMappingStatus());
        r.setAvoidSameGroupInFirstRound(c.getAvoidSameGroupInFirstRound());
        r.setRandomSeed(c.getRandomSeed());
        r.setVersion(c.getVersion());
        r.setConfirmedAt(c.getConfirmedAt());
        r.setConfirmedBy(c.getConfirmedBy() == null ? null : c.getConfirmedBy().getId());
        return r;
    }
    // 2. QUALIFICATION AND MAPPING
    public QualificationSlotResponse slot(QualificationSlot s) {
        if (s == null) return null;
        var r = new QualificationSlotResponse();
        r.setGroupId(s.groupId()); r.setGroupName(s.groupName()); r.setQualificationRank(s.qualificationRank());
        return r;
    }
    public KnockoutMappingSlotResponse mappingSlot(KnockoutMappingSlot s) {
        var r = new KnockoutMappingSlotResponse();
        r.setBracketMatchNumber(s.bracketMatchNumber()); r.setParticipantSide(s.participantSide());
        r.setQualificationSlot(slot(s.qualificationSlot())); return r;
    }
    public KnockoutQualificationResponse qualifiers(MatchScheduleKnockoutConfig c, KnockoutMappingRequest q, List<QualificationSlot> slots) {
        var r = new KnockoutQualificationResponse();
        r.setMatchScheduleId(c.getMatchSchedule().getId()); r.setVersion(c.getVersion());
        r.setGroupConfigurationId(q.groupConfigurationId()); r.setGroupConfigurationVersion(q.groupConfigurationVersion());
        r.setQualifiersPerGroup(q.qualifiersPerGroup()); r.setTotalQualifiers(q.totalQualifiers());
        r.setQualificationSlots(slots.stream().map(this::slot).toList()); return r;
    }
    public KnockoutMappingResponse mapping(MatchScheduleKnockoutConfig c, KnockoutMappingRequest q, KnockoutMappingResult m, boolean preview) {
        var r = new KnockoutMappingResponse();
        r.setMatchScheduleId(c.getMatchSchedule().getId()); r.setConfiguration(configuration(c));
        r.setMappingMethod(c.getMappingMethod()); r.setRandomSeed(m == null ? c.getRandomSeed() : m.randomSeed());
        r.setPreview(preview); r.setTotalQualifiers(q.totalQualifiers());
        r.setMappings(m == null ? List.of() : m.mappings().stream().map(this::mappingSlot).toList()); return r;
    }
    // 3. BRACKET
    public KnockoutParticipantSourceResponse source(KnockoutParticipantSource s) {
        if (s == null) return null;
        var r = new KnockoutParticipantSourceResponse(); r.setSourceType(s.sourceType());
        r.setQualificationSlot(slot(s.qualificationSlot())); r.setSourceMatchNumber(s.sourceMatchNumber()); return r;
    }
    public DynamicKnockoutMatchResponse match(DynamicKnockoutMatch m) {
        var r = new DynamicKnockoutMatchResponse(); r.setBracketMatchNumber(m.bracketMatchNumber());
        r.setRoundNumber(m.roundNumber()); r.setMatchStage(m.matchStage());
        r.setHomeSource(source(m.homeSource())); r.setAwaySource(source(m.awaySource())); return r;
    }
    public DynamicKnockoutBracketResponse bracket(MatchScheduleKnockoutConfig c, DynamicKnockoutBracketResult b) {
        var r = new DynamicKnockoutBracketResponse(); r.setMatchScheduleId(c.getMatchSchedule().getId());
        r.setVersion(c.getVersion()); r.setMappingStatus(c.getMappingStatus());
        r.setTotalQualifiers(b.request().totalQualifiers()); r.setTotalRounds(b.request().totalRounds());
        r.setTotalMatches(b.request().totalMatches()); r.setMatches(b.matches().stream().map(this::match).toList()); return r;
    }
}
