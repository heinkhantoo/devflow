package com.devflow.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.devflow.backend.entity.Invitation;
import com.devflow.backend.enums.InvitationStatus;

import java.util.UUID;
import java.util.List;
import java.util.Optional;

public interface InvitationRepository extends JpaRepository<Invitation, UUID> {

    List<Invitation> findByProject_ProjectIdAndStatus(UUID projectId,
            InvitationStatus status);

    Optional<Invitation> findByTokenHash(String tokenHash);

    Optional<Invitation> findByProject_ProjectIdAndInviteeEmailIgnoreCaseAndStatus(
            UUID projectId, String inviteeEmail, InvitationStatus status);

}
