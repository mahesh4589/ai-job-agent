package com.api.email_service.dto;

public record GmailMessageResponse(
        String id,
        String threadId,
        String subject,
        String from,
        String receivedAt,
        String snippet,
        String bodyText) {}
