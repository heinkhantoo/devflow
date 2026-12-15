package com.devflow.backend.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.devflow.backend.entity.Task;
import com.devflow.backend.enums.TaskStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {

        List<Task> findByProject_ProjectId(UUID projectId);

        Page<Task> findByProject_ProjectId(UUID projectId, Pageable pageable);

        List<Task> findByProject_ProjectIdAndStatus(UUID projectId,
                        TaskStatus status);

        List<Task> findByAssignee_UserId(UUID userId);

        // ---- Custom Queries ----
        @Query("""
                        SELECT t
                        FROM Task t
                        WHERE t.project.projectId = :projectId
                        AND t.dueDate < :today
                        AND t.status <> :completedStatus
                        ORDER BY t.dueDate ASC
                        """)
        List<Task> findOverdueTasks(@Param("projectId") UUID projectId,
                        @Param("today") LocalDate today,
                        @Param("completedStatus") TaskStatus status);
}
