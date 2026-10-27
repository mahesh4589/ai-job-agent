package com.api.resume_service.repository;
import com.api.resume_service.model.ResumeDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
public interface ResumeDocumentRepository extends JpaRepository<ResumeDocument,UUID> {
 List<ResumeDocument> findAllByOwnerIdOrderByCreatedAtDesc(String ownerId);
 Optional<ResumeDocument> findByIdAndOwnerId(UUID id,String ownerId);
}