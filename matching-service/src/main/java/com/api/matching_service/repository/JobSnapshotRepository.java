package com.api.matching_service.repository;
import com.api.matching_service.model.JobSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface JobSnapshotRepository extends JpaRepository<JobSnapshot, UUID> {}
