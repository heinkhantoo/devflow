package com.devflow.backend.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.devflow.backend.entity.Comment;

import java.util.List;
import java.util.UUID;

public interface CommentRepository extends JpaRepository<Comment, UUID> {

    List<Comment> findByTask_TaskIdOrderByCreatedAtAsc(UUID taskId);

    Page<Comment> findByTask_TaskId(UUID taskId, Pageable pageable);

}
