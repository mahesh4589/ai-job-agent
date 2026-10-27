package com.api.resume_service.controller;

import com.api.resume_service.dto.ApiResponse;
import com.api.resume_service.dto.ResumeResponse;
import com.api.resume_service.model.ResumeDocument;
import com.api.resume_service.service.ResumeService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resumes")
@Tag(name = "Resumes", description = "Resume upload and management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class ResumeController {
    private final ResumeService service;

    public ResumeController(ResumeService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ResumeResponse>> upload(Authentication auth, @RequestPart("file") MultipartFile file) {
        ResumeResponse data = ResumeResponse.from(service.upload(auth.getName(), file));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Resume uploaded successfully", data, HttpStatus.CREATED.value()));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ResumeResponse>>> list(Authentication auth) {
        List<ResumeResponse> data = service.list(auth.getName()).stream().map(ResumeResponse::from).toList();
        return ResponseEntity.ok(ApiResponse.success("Resumes retrieved successfully", data, HttpStatus.OK.value()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ResumeResponse>> get(Authentication auth, @PathVariable UUID id) {
        ResumeResponse data = ResumeResponse.from(service.getOwned(auth.getName(), id));
        return ResponseEntity.ok(ApiResponse.success("Resume retrieved successfully", data, HttpStatus.OK.value()));
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<InputStreamResource> download(Authentication auth, @PathVariable UUID id) {
        ResumeDocument document = service.getOwned(auth.getName(), id);
        InputStream stream = service.download(auth.getName(), id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(document.getContentType()))
                .contentLength(document.getSizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(document.getOriginalFilename()).build().toString())
                .body(new InputStreamResource(stream));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(Authentication auth, @PathVariable UUID id) {
        service.delete(auth.getName(), id);
        return ResponseEntity.ok(ApiResponse.success("Resume deleted successfully", null, HttpStatus.OK.value()));
    }
}