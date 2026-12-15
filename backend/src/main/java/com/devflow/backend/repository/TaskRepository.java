package com.devflow.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.devflow.backend.entity.Task;
import com.devflow.backend.enums.TaskStatus;

import java.util.List;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    List<Task> findByProject_ProjectId(UUID projectId);

    List<Task> findByProject_ProjectIdAndStatus(UUID projectId, TaskStatus status);

    List<Task> findByAssignee_UserId(UUID userId);

}
