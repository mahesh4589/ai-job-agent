package com.api.matching_service.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="matching_outbox_events",indexes=@Index(name="ix_matching_outbox_pending",columnList="published_at,created_at"))
public class MatchOutboxEvent {
    @Id private UUID id;
    @Column(nullable=false,length=200) private String topic;
    @Column(name="message_key",nullable=false,length=160) private String messageKey;
    @Column(nullable=false,columnDefinition="text") private String payload;
    @Column(name="created_at",nullable=false) private Instant createdAt;
    @Column(name="published_at") private Instant publishedAt;
    @Column(nullable=false) private int attempts;
    @Column(name="last_error",length=500) private String lastError;
    protected MatchOutboxEvent() {}
    public MatchOutboxEvent(UUID id,String topic,String key,String payload){this.id=id;this.topic=topic;this.messageKey=key;this.payload=payload;this.createdAt=Instant.now();}
    public UUID getId(){return id;} public String getTopic(){return topic;} public String getMessageKey(){return messageKey;} public String getPayload(){return payload;} public int getAttempts(){return attempts;}
    public void markPublished(){publishedAt=Instant.now();lastError=null;} public void markFailed(String error){attempts++;lastError=error==null?"publish failed":error.substring(0,Math.min(500,error.length()));}
}
