package com.api.matching_service.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "match_resume_profiles")
public class ResumeSnapshot {
    @Id @Column(name="resume_id") private UUID resumeId;
    @Column(name="owner_id", nullable=false, length=160) private String ownerId;
    @Column(name="skills_json", nullable=false, columnDefinition="text") private String skillsJson;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    protected ResumeSnapshot() {}
    public ResumeSnapshot(UUID id, String ownerId, String skillsJson) { this.resumeId=id; this.ownerId=ownerId; this.skillsJson=skillsJson; this.updatedAt=Instant.now(); }
    public UUID getResumeId(){return resumeId;} public String getOwnerId(){return ownerId;} public String getSkillsJson(){return skillsJson;}
    public void refresh(String ownerId,String skillsJson){this.ownerId=ownerId;this.skillsJson=skillsJson;this.updatedAt=Instant.now();}
}
