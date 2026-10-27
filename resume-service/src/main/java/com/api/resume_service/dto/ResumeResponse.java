package com.api.resume_service.dto;

import com.api.resume_service.model.ResumeDocument;
import java.time.Instant;
import java.util.UUID;

public record ResumeResponse(UUID id, String filename, String contentType, long sizeBytes, String sha256, Instant createdAt) {
    public static ResumeResponse from(ResumeDocument document) {
        return new ResumeResponse(document.getId(), document.getOriginalFilename(), document.getContentType(), document.getSizeBytes(), document.getSha256(), document.getCreatedAt());
    }
}