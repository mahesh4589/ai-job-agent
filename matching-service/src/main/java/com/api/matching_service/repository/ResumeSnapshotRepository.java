package com.api.matching_service.repository;
import com.api.matching_service.model.ResumeSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface ResumeSnapshotRepository extends JpaRepository<ResumeSnapshot, UUID> {}
