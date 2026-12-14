package com.devflow.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.devflow.backend.entity.Invitation;

import java.util.UUID;

public interface InvitationRepository extends JpaRepository<Invitation, UUID> {

}
