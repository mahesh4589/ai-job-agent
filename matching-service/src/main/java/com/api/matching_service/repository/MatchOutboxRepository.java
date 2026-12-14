package com.api.matching_service.repository;
import com.api.matching_service.model.MatchOutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;
public interface MatchOutboxRepository extends JpaRepository<MatchOutboxEvent, UUID> {
    List<MatchOutboxEvent> findTop50ByPublishedAtIsNullAndAttemptsLessThanOrderByCreatedAtAsc(int attempts);
}
