package com.yugo.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.yugo.auth.entity.User;
import com.yugo.auth.entity.UserDocuments;
import com.yugo.auth.entity.enums.DocumentVerificationStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserDocumentRepository extends JpaRepository<UserDocuments, UUID> {

    List<UserDocuments> findByStatus(DocumentVerificationStatus status);

    List<UserDocuments> findByUser(User user);

    Optional<UserDocuments> findByIdAndStatus(UUID documentId, DocumentVerificationStatus status);
}
