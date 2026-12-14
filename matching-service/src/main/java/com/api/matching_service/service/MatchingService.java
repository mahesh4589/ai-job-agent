package com.api.matching_service.service;

import com.api.matching_service.dto.MatchResultResponse;
import com.api.matching_service.event.JobDiscoveredEvent;
import com.api.matching_service.event.JobMatchCompletedEvent;
import com.api.matching_service.event.ResumeParsedEvent;
import com.api.matching_service.model.JobSnapshot;
import com.api.matching_service.model.MatchOutboxEvent;
import com.api.matching_service.model.MatchResult;
import com.api.matching_service.model.ResumeSnapshot;
import com.api.matching_service.repository.JobSnapshotRepository;
import com.api.matching_service.repository.MatchOutboxRepository;
import com.api.matching_service.repository.MatchResultRepository;
import com.api.matching_service.repository.ResumeSnapshotRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

@Service
public class MatchingService {
    private static final Logger log = LoggerFactory.getLogger(MatchingService.class);
    private final ResumeSnapshotRepository resumes;
    private final JobSnapshotRepository jobs;
    private final MatchResultRepository matches;
    private final MatchOutboxRepository outbox;
    private final ObjectMapper mapper;
    private final JobSkillExtractor extractor;
    private final String completedTopic;
    private final int publishMinimumScore;

    public MatchingService(ResumeSnapshotRepository resumes, JobSnapshotRepository jobs,
                           MatchResultRepository matches, MatchOutboxRepository outbox,
                           ObjectMapper mapper, JobSkillExtractor extractor,
                           @Value("${matching.kafka.topics.completed:job.match.completed.v1}") String completedTopic,
                           @Value("${matching.publish.minimum-score:1}") int publishMinimumScore) {
        this.resumes=resumes; this.jobs=jobs; this.matches=matches; this.outbox=outbox;
        this.mapper=mapper; this.extractor=extractor; this.completedTopic=completedTopic;
        this.publishMinimumScore=publishMinimumScore;
    }

    @Transactional
    public synchronized void acceptResume(ResumeParsedEvent event, String sourceTopic, long offset) {
        if(event==null || event.resumeId()==null || event.ownerId()==null || event.ownerId().isBlank())
            throw new IllegalArgumentException("Resume parsed event is missing resumeId or ownerId");
        LinkedHashSet<String> skillNames=new LinkedHashSet<>();
        if(event.skills()!=null) event.skills().stream().filter(s->s!=null && s.name()!=null && !s.name().isBlank()).forEach(s->skillNames.add(s.name().trim()));
        if(event.technologies()!=null) event.technologies().stream().filter(s->s!=null && s.name()!=null && !s.name().isBlank()).forEach(s->skillNames.add(s.name().trim()));
        String skillsJson=write(skillNames.stream().toList());
        ResumeSnapshot resume=resumes.findById(event.resumeId()).orElse(null);
        if(resume==null) resume=new ResumeSnapshot(event.resumeId(),event.ownerId(),skillsJson); else resume.refresh(event.ownerId(),skillsJson);
        resumes.save(resume);
        for(JobSnapshot job:jobs.findAll()) evaluate(resume,job);
        log.info("Resume profile accepted eventId={} resumeId={} sourceTopic={} sourceOffset={} skills={} candidateJobs={}",
                event.eventId(),event.resumeId(),sourceTopic,offset,skillNames.size(),jobs.count());
    }

    @Transactional
    public synchronized void acceptJob(JobDiscoveredEvent event, String sourceTopic, long offset) {
        if(event==null || event.job()==null || event.job().id()==null)
            throw new IllegalArgumentException("Job discovered event is missing job id");
        var data=event.job();
        JobSnapshot job=jobs.findById(data.id()).orElse(null);
        if(job==null) job=new JobSnapshot(data.id(),safe(data.title()),safe(data.company()),safe(data.location()),safe(data.description()),data.url());
        else job.refresh(safe(data.title()),safe(data.company()),safe(data.location()),safe(data.description()),data.url());
        jobs.save(job);
        for(ResumeSnapshot resume:resumes.findAll()) evaluate(resume,job);
        log.info("Job accepted eventId={} jobId={} sourceTopic={} sourceOffset={} candidateResumes={}",
                event.eventId(),data.id(),sourceTopic,offset,resumes.count());
    }

    @Transactional(readOnly=true)
    public List<MatchResultResponse> listForOwner(String ownerId, UUID resumeId) {
        if(ownerId==null || ownerId.isBlank()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var rows=resumeId==null?matches.findAllByOwnerIdOrderByScoreDescUpdatedAtDesc(ownerId):matches.findAllByOwnerIdAndResumeIdOrderByScoreDescUpdatedAtDesc(ownerId,resumeId);
        return rows.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly=true)
    public MatchResultResponse getForOwner(String ownerId, UUID id) {
        MatchResult result=matches.findById(id).filter(m->m.getOwnerId().equals(ownerId)).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Match not found"));
        return toResponse(result);
    }

    private void evaluate(ResumeSnapshot resume, JobSnapshot job) {
        List<String> resumeSkills=read(resume.getSkillsJson());
        List<String> required=extractor.extract(job.getTitle()+" "+job.getDescription());
        LinkedHashSet<String> skillSet=new LinkedHashSet<>(resumeSkills);
        List<String> matched=required.stream().filter(skillSet::contains).toList();
        List<String> missing=required.stream().filter(skill->!skillSet.contains(skill)).toList();
        int score=required.isEmpty()?0:(int)Math.round(matched.size()*100.0/required.size());
        MatchResult result=matches.findByResumeIdAndJobId(resume.getResumeId(),job.getJobId()).orElse(null);
        boolean changed=result==null || result.getScore()!=score || !result.getMatchedSkillsJson().equals(write(matched))
                || !result.getRequiredSkillsJson().equals(write(required)) || !result.getMissingSkillsJson().equals(write(missing))
                || !result.getJobTitle().equals(job.getTitle()) || !result.getCompany().equals(job.getCompany()) || !java.util.Objects.equals(result.getUrl(),job.getUrl());
        if(!changed) return;
        if(result==null) result=new MatchResult(resume.getResumeId(),resume.getOwnerId(),job.getJobId(),job.getTitle(),job.getCompany(),job.getUrl(),score,write(matched),write(required),write(missing));
        else result.refresh(job.getTitle(),job.getCompany(),job.getUrl(),score,write(matched),write(required),write(missing));
        result=matches.saveAndFlush(result);
        if(score>=publishMinimumScore) {
            UUID eventId=UUID.randomUUID();
            JobMatchCompletedEvent event=new JobMatchCompletedEvent(eventId,"job.match.completed.v1",java.time.Instant.now(),result.getId(),resume.getResumeId(),resume.getOwnerId(),job.getJobId(),job.getTitle(),job.getCompany(),job.getUrl(),score,matched,required,missing);
            outbox.save(new MatchOutboxEvent(eventId,completedTopic,job.getJobId().toString(),write(event)));
            log.info("Job match calculated matchId={} resumeId={} jobId={} score={} matchedSkillCount={} requiredSkillCount={} eventId={}",result.getId(),resume.getResumeId(),job.getJobId(),score,matched.size(),required.size(),eventId);
        }
    }

    private MatchResultResponse toResponse(MatchResult m) { return MatchResultResponse.from(m,read(m.getMatchedSkillsJson()),read(m.getRequiredSkillsJson()),read(m.getMissingSkillsJson())); }
    private String write(Object value) { try{return mapper.writeValueAsString(value);}catch(JsonProcessingException e){throw new IllegalStateException("Could not serialize matching data",e);} }
    private List<String> read(String value) { try{return mapper.readValue(value,new TypeReference<>(){});}catch(JsonProcessingException e){throw new IllegalStateException("Stored matching data is invalid",e);} }
    private static String safe(String value) { return value==null?"":value; }
}
