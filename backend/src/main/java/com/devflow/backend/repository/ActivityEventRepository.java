package com.devflow.backend.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.devflow.backend.entity.ActivityEvent;

import java.util.List;
import java.util.UUID;

public interface ActivityEventRepository extends JpaRepository<ActivityEvent, UUID> {

    List<ActivityEvent> findByProject_ProjectIdOrderByCreatedAtDesc(UUID projectId);

    Page<ActivityEvent> findByProject_ProjectId(UUID projectId, Pageable pageable);
}
