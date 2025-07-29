package com.yugo.auth.repository;



import com.yugo.auth.entity.User;
import com.yugo.auth.entity.UserDocument;
import com.yugo.auth.entity.enums.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;



@Repository
public interface UserDocumentRepository extends JpaRepository<UserDocument, UUID> {
    List<UserDocument> findByStatus(DocumentStatus status);
    List<UserDocument> findByUser(User user);
    Optional<UserDocument> findByDocIdAndStatus(UUID docId, DocumentStatus status);
    List<UserDocument> findByVerificationRequest_RequestId(UUID requestId);
}