package com.api.resume_service.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "resume_documents", indexes = {@Index(name = "idx_resume_owner_created", columnList = "owner_id,created_at")}, uniqueConstraints = @UniqueConstraint(name = "uk_resume_storage_key", columnNames = "storage_key"))
public class ResumeDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "owner_id", nullable = false, length = 160)
    private String ownerId;
    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;
    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;
    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;
    @Column(name = "sha256", nullable = false, length = 64)
    private String sha256;
    @Column(name = "storage_key", nullable = false, length = 500)
    private String storageKey;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ResumeDocument() {
    }

    public ResumeDocument(String ownerId, String originalFilename, String contentType, long sizeBytes, String sha256, String storageKey) {
        this.ownerId = ownerId;
        this.originalFilename = originalFilename;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.sha256 = sha256;
        this.storageKey = storageKey;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}