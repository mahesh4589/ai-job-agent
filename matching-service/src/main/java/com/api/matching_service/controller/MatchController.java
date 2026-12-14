package com.api.matching_service.controller;

import com.api.matching_service.dto.ApiResponse;
import com.api.matching_service.dto.MatchResultResponse;
import com.api.matching_service.service.MatchingService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@SecurityRequirement(name="bearerAuth")
@RequestMapping("/api/v1/matches")
public class MatchController {
    private final MatchingService service;
    public MatchController(MatchingService service){this.service=service;}
    @GetMapping
    public ResponseEntity<ApiResponse<List<MatchResultResponse>>> list(Authentication auth,@RequestParam(required=false) UUID resumeId){
        return ResponseEntity.ok(ApiResponse.success("Matches retrieved successfully",service.listForOwner(auth.getName(),resumeId),HttpStatus.OK.value()));
    }
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MatchResultResponse>> get(Authentication auth,@PathVariable UUID id){
        return ResponseEntity.ok(ApiResponse.success("Match retrieved successfully",service.getForOwner(auth.getName(),id),HttpStatus.OK.value()));
    }
}


