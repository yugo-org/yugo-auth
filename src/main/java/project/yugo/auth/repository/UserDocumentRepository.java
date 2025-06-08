package project.yugo.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import project.yugo.auth.entity.UserDocuments;
import java.util.List;

@Repository
public interface UserDocumentRepository extends JpaRepository<UserDocuments, UUID> {

    List<UserDocuments> findByStatus(DocumentStatus status);

    List<UserDocuments> findByUserId(UUID userId);

    Optional<UserDocuments> findByIdAndStatus(UUID documentId, DocumentStatus status);
}
