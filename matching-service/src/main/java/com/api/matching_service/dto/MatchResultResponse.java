package com.api.matching_service.dto;

import com.api.matching_service.model.MatchResult;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MatchResultResponse(UUID id, UUID resumeId, UUID jobId, String jobTitle, String company,
                                  String url, int score, List<String> matchedSkills,
                                  List<String> requiredSkills, List<String> missingSkills, Instant updatedAt) {
    public static MatchResultResponse from(MatchResult m, List<String> matched, List<String> required, List<String> missing) {
        return new MatchResultResponse(m.getId(),m.getResumeId(),m.getJobId(),m.getJobTitle(),m.getCompany(),m.getUrl(),m.getScore(),matched,required,missing,m.getUpdatedAt());
    }
}
