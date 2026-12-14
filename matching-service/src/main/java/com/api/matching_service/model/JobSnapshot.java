package com.api.matching_service.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "match_job_postings")
public class JobSnapshot {
    @Id @Column(name="job_id") private UUID jobId;
    @Column(nullable=false,length=200) private String title;
    @Column(nullable=false,length=200) private String company;
    @Column(nullable=false,length=200) private String location;
    @Column(nullable=false,columnDefinition="text") private String description;
    @Column(length=2048) private String url;
    @Column(nullable=false) private Instant updatedAt;
    protected JobSnapshot() {}
    public JobSnapshot(UUID id,String title,String company,String location,String description,String url){this.jobId=id;refresh(title,company,location,description,url);}
    public UUID getJobId(){return jobId;} public String getTitle(){return title;} public String getCompany(){return company;} public String getLocation(){return location;} public String getDescription(){return description;} public String getUrl(){return url;}
    public void refresh(String title,String company,String location,String description,String url){this.title=title;this.company=company;this.location=location;this.description=description;this.url=url;this.updatedAt=Instant.now();}
}
