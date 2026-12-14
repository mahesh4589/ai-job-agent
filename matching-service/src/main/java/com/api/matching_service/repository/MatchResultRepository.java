package com.api.matching_service.repository;
import com.api.matching_service.model.MatchResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
public interface MatchResultRepository extends JpaRepository<MatchResult, UUID> {
    Optional<MatchResult> findByResumeIdAndJobId(UUID resumeId, UUID jobId);
    List<MatchResult> findAllByOwnerIdOrderByScoreDescUpdatedAtDesc(String ownerId);
    List<MatchResult> findAllByOwnerIdAndResumeIdOrderByScoreDescUpdatedAtDesc(String ownerId, UUID resumeId);
}
