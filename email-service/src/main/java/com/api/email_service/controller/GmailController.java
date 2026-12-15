package com.api.email_service.controller;

import com.api.email_service.dto.ApiResponse;
import com.api.email_service.dto.GmailConnectionResponse;
import com.api.email_service.dto.GmailMessageResponse;
import com.api.email_service.service.GmailApiService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/gmail")
public class GmailController {
    private final GmailApiService gmailApiService;
    private final OAuth2AuthorizedClientService authorizedClientService;

    public GmailController(GmailApiService gmailApiService,
                           OAuth2AuthorizedClientService authorizedClientService) {
        this.gmailApiService = gmailApiService;
        this.authorizedClientService = authorizedClientService;
    }

    @GetMapping("/connect")
    public org.springframework.web.servlet.view.RedirectView connect() {
        return new org.springframework.web.servlet.view.RedirectView("/oauth2/authorization/google");
    }

    @GetMapping("/status")
    public ApiResponse<GmailConnectionResponse> status(Authentication authentication) {
        OAuth2User user = (OAuth2User) authentication.getPrincipal();
        boolean connected = authorizedClientService.loadAuthorizedClient("google", authentication.getName()) != null;
        return ApiResponse.success("Gmail connection status retrieved",
                new GmailConnectionResponse(connected, connected ? user.getAttribute("email") : null), HttpStatus.OK.value());
    }

    @GetMapping("/messages")
    public ApiResponse<List<GmailMessageResponse>> messages(
            Authentication authentication,
            @RequestParam(defaultValue = "newer_than:30d") String query,
            @RequestParam(defaultValue = "20") int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return ApiResponse.success("Gmail messages retrieved",
                gmailApiService.listMessages(authentication, query, safeLimit), HttpStatus.OK.value());
    }

    @PostMapping("/disconnect")
    public ApiResponse<Void> disconnect(Authentication authentication) {
        authorizedClientService.removeAuthorizedClient("google", authentication.getName());
        return ApiResponse.success("Gmail disconnected", null, HttpStatus.OK.value());
    }
}


