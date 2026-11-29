package com.auction.matchschedule.service;

import com.auction.matchschedule.dto.request.MatchScheduleCreateRequest;
import com.auction.matchschedule.dto.response.preview.MatchSchedulePreviewResponse;

/**
 * Service contract for generating temporary match schedule previews.
 *
 * Preview generation performs schedule capacity calculation,
 * fixture simulation and schedule analysis without persisting
 * match schedules, team draws or fixtures into the database.
 */
public interface MatchSchedulePreviewService {

    // ==========================================
    // 1. GENERATE MATCH SCHEDULE PREVIEW
    // ==========================================

    /**
     * Generates a temporary match schedule preview using
     * the supplied scheduling configuration.
     *
     * @param request match schedule configuration
     * @return simulated schedule preview containing capacity,
     *         team draws, fixtures, analysis and recommendations
     */
    MatchSchedulePreviewResponse previewSchedule(
            MatchScheduleCreateRequest request);
}