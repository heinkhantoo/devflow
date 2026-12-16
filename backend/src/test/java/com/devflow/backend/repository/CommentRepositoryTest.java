
package com.devflow.backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import com.devflow.backend.config.JpaAuditingConfig;
import com.devflow.backend.entity.Comment;
import com.devflow.backend.entity.Project;
import com.devflow.backend.entity.Task;
import com.devflow.backend.entity.User;
import com.devflow.backend.enums.TaskPriority;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
class CommentRepositoryTest {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Test
    void shouldFindCommentsByTaskIdInAscendingOrder() {
        User owner = userRepository
                .save(new User("John Doe", "john@example.com", "hash_password"));

        Project project = projectRepository.save(new Project("Sales", null, owner));

        Task task = createTask(project, owner);
        taskRepository.save(task);

        Comment first = new Comment(task, owner, "First comment");
        Comment second = new Comment(task, owner, "Second comment");

        commentRepository.saveAll(List.of(first, second));

        List<Comment> result = commentRepository
                .findByTask_TaskIdOrderByCreatedAtAsc(task.getTaskId());

        assertThat(result).hasSize(2);
        assertThat(result).extracting(comment -> comment.getContent())
                .containsExactly("First comment", "Second comment");
    }

    @Test
    void shouldReturnCommentsInPages() {
        User owner = userRepository
                .save(new User("John Doe", "john@example.com", "hash_password"));

        Project project = projectRepository.save(new Project("Sales", null, owner));

        Task task = createTask(project, owner);
        taskRepository.save(task);

        commentRepository.saveAll(List.of(new Comment(task, owner, "Comment 1"),
                new Comment(task, owner, "Comment 2"),
                new Comment(task, owner, "Comment 3")));

        Page<Comment> result = commentRepository.findByTask_TaskId(task.getTaskId(),
                PageRequest.of(0, 2));

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getTotalPages()).isEqualTo(2);
    }

    private Task createTask(Project project, User creator) {
        return new Task(project, creator, "Test task", null, TaskPriority.MEDIUM,
                null);
    }
}
