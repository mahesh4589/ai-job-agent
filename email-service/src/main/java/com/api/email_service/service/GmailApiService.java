package com.api.email_service.service;

import com.api.email_service.dto.GmailMessageResponse;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service
public class GmailApiService {
    private static final String REGISTRATION_ID = "google";
    private static final String API = "https://gmail.googleapis.com/gmail/v1/users/me";
    private final OAuth2AuthorizedClientManager authorizedClientManager;
    private final RestClient restClient = RestClient.builder().build();

    public GmailApiService(OAuth2AuthorizedClientManager authorizedClientManager) {
        this.authorizedClientManager = authorizedClientManager;
    }

    public List<GmailMessageResponse> listMessages(Authentication authentication, String query, int limit) {
        OAuth2AuthorizeRequest authorizeRequest = OAuth2AuthorizeRequest
                .withClientRegistrationId(REGISTRATION_ID)
                .principal(authentication)
                .build();
        OAuth2AuthorizedClient client = authorizedClientManager.authorize(authorizeRequest);
        if (client == null || client.getAccessToken() == null) {
            throw new IllegalStateException("Gmail is not connected. Start at /oauth2/authorization/google.");
        }

        JsonNode list = restClient.get()
                .uri(builder -> builder.scheme("https").host("gmail.googleapis.com").path("/gmail/v1/users/me/messages")
                        .queryParam("maxResults", limit)
                        .queryParam("q", query)
                        .build())
                .headers(headers -> headers.setBearerAuth(client.getAccessToken().getTokenValue()))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve().body(JsonNode.class);

        List<GmailMessageResponse> messages = new ArrayList<>();
        if (list == null || !list.has("messages")) return messages;
        for (JsonNode item : list.path("messages")) {
            String id = item.path("id").asText();
            JsonNode message = restClient.get()
                    .uri(builder -> builder.scheme("https").host("gmail.googleapis.com").path("/gmail/v1/users/me/messages/{id}").queryParam("format", "full").build(id))
                    .headers(headers -> headers.setBearerAuth(client.getAccessToken().getTokenValue()))
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve().body(JsonNode.class);
            if (message != null) messages.add(toResponse(message));
        }
        return messages;
    }

    private GmailMessageResponse toResponse(JsonNode message) {
        JsonNode payload = message.path("payload");
        String subject = header(payload, "Subject");
        String from = header(payload, "From");
        String receivedAt = message.hasNonNull("internalDate")
                ? Instant.ofEpochMilli(message.path("internalDate").asLong()).toString() : null;
        String body = extractText(payload);
        return new GmailMessageResponse(
                message.path("id").asText(),
                message.path("threadId").asText(),
                subject,
                from,
                receivedAt,
                message.path("snippet").asText(""),
                body);
    }

    private String header(JsonNode payload, String name) {
        for (JsonNode header : payload.path("headers")) {
            if (name.equalsIgnoreCase(header.path("name").asText())) {
                return header.path("value").asText();
            }
        }
        return "";
    }

    private String extractText(JsonNode part) {
        String mimeType = part.path("mimeType").asText("");
        String data = part.path("body").path("data").asText("");
        if (!data.isBlank() && (mimeType.equalsIgnoreCase("text/plain") || !part.has("parts"))) {
            try {
                return new String(Base64.getUrlDecoder().decode(data), StandardCharsets.UTF_8);
            } catch (IllegalArgumentException ignored) {
                return "";
            }
        }
        for (JsonNode child : part.path("parts")) {
            String text = extractText(child);
            if (!text.isBlank()) return text;
        }
        return "";
    }
}

