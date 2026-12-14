package com.devflow.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.devflow.backend.entity.Project;

import java.util.List;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

    List<Project> findByOwner_UserId(UUID userId);

}
