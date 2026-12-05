package com.auction.matchschedule.service;

import java.util.UUID;
import com.auction.matchschedule.dto.request.*;
import com.auction.matchschedule.dto.response.*;

public interface MatchScheduleKnockoutService {
    // 1. KNOCKOUT OPERATIONS
    MatchScheduleKnockoutConfigResponse getConfiguration(UUID scheduleId);
    KnockoutQualificationResponse getQualifiers(UUID scheduleId);
    KnockoutMappingResponse getMappings(UUID scheduleId);
    KnockoutMappingResponse saveManualMapping(UUID scheduleId, KnockoutManualMappingRequest request);
    KnockoutMappingResponse previewRandomMapping(UUID scheduleId, KnockoutRandomPreviewRequest request);
    KnockoutMappingResponse confirmRandomMapping(UUID scheduleId, KnockoutRandomConfirmRequest request);
    KnockoutMappingResponse confirmMapping(UUID scheduleId, KnockoutMappingConfirmRequest request);
    DynamicKnockoutBracketResponse getBracket(UUID scheduleId);
}
