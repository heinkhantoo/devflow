package com.devflow.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.devflow.backend.entity.ProjectMembership;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface ProjectMembershipRepository extends JpaRepository<ProjectMembership, UUID> {

    Optional<ProjectMembership> findByProject_ProjectIdAndUser_UserId(UUID projectId, UUID userId);

    List<ProjectMembership> findByProject_ProjectId(UUID projectId);

    List<ProjectMembership> findByUser_UserId(UUID userId);

}
