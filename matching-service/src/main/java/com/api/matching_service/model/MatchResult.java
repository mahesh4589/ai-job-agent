package com.api.matching_service.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="job_matches", uniqueConstraints=@UniqueConstraint(name="uk_match_resume_job",columnNames={"resume_id","job_id"}), indexes=@Index(name="ix_matches_owner_score",columnList="owner_id,score"))
public class MatchResult {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(name="resume_id",nullable=false) private UUID resumeId;
    @Column(name="owner_id",nullable=false,length=160) private String ownerId;
    @Column(name="job_id",nullable=false) private UUID jobId;
    @Column(name="job_title",nullable=false,length=200) private String jobTitle;
    @Column(name="company_name",nullable=false,length=200) private String company;
    @Column(length=2048) private String url;
    @Column(nullable=false) private int score;
    @Column(name="matched_skills_json",nullable=false,columnDefinition="text") private String matchedSkillsJson;
    @Column(name="required_skills_json",nullable=false,columnDefinition="text") private String requiredSkillsJson;
    @Column(name="missing_skills_json",nullable=false,columnDefinition="text") private String missingSkillsJson;
    @Column(name="updated_at",nullable=false) private Instant updatedAt;
    protected MatchResult() {}
    public MatchResult(UUID resumeId,String ownerId,UUID jobId,String title,String company,String url,int score,String matched,String required,String missing){this.resumeId=resumeId;this.ownerId=ownerId;this.jobId=jobId;refresh(title,company,url,score,matched,required,missing);}
    public void refresh(String title,String company,String url,int score,String matched,String required,String missing){this.jobTitle=title;this.company=company;this.url=url;this.score=score;this.matchedSkillsJson=matched;this.requiredSkillsJson=required;this.missingSkillsJson=missing;this.updatedAt=Instant.now();}
    public UUID getId(){return id;} public UUID getResumeId(){return resumeId;} public String getOwnerId(){return ownerId;} public UUID getJobId(){return jobId;} public String getJobTitle(){return jobTitle;} public String getCompany(){return company;} public String getUrl(){return url;} public int getScore(){return score;} public String getMatchedSkillsJson(){return matchedSkillsJson;} public String getRequiredSkillsJson(){return requiredSkillsJson;} public String getMissingSkillsJson(){return missingSkillsJson;} public Instant getUpdatedAt(){return updatedAt;}
}
