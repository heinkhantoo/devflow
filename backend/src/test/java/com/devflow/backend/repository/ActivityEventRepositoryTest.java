
package com.devflow.backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import com.devflow.backend.config.JpaAuditingConfig;
import com.devflow.backend.entity.ActivityEvent;
import com.devflow.backend.entity.Project;
import com.devflow.backend.entity.User;
import com.devflow.backend.enums.ActivityEntityType;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
class ActivityEventRepositoryTest {

    @Autowired
    private ActivityEventRepository activityEventRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Test
    void shouldFindActivityEventsByProjectIdInDescendingOrder() {
        User owner = userRepository
                .save(new User("John Doe", "john@example.com", "hash_password"));

        Project project = projectRepository.save(new Project("Sales", null, owner));

        ActivityEvent first = createEvent(project, owner, "PROJECT_CREATED",
                ActivityEntityType.PROJECT);

        ActivityEvent second = createEvent(project, owner, "TASK_CREATED",
                ActivityEntityType.TASK);

        activityEventRepository.saveAll(List.of(first, second));

        List<ActivityEvent> result = activityEventRepository
                .findByProject_ProjectIdOrderByCreatedAtDesc(project.getProjectId());

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getEventType()).isEqualTo("TASK_CREATED");
        assertThat(result.get(1).getEventType()).isEqualTo("PROJECT_CREATED");
    }

    @Test
    void shouldReturnActivityEventsInPages() {
        User owner = userRepository
                .save(new User("John Doe", "john@example.com", "hash_password"));

        Project project = projectRepository.save(new Project("Sales", null, owner));

        activityEventRepository.saveAll(List.of(
                createEvent(project, owner, "PROJECT_CREATED",
                        ActivityEntityType.PROJECT),
                createEvent(project, owner, "TASK_CREATED", ActivityEntityType.TASK),
                createEvent(project, owner, "TASK_UPDATED",
                        ActivityEntityType.TASK)));

        Page<ActivityEvent> result = activityEventRepository.findByProject_ProjectId(
                project.getProjectId(), PageRequest.of(0, 2));

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getTotalPages()).isEqualTo(2);
    }

    private ActivityEvent createEvent(Project project, User actor, String eventType,
            ActivityEntityType entityType) {
        return new ActivityEvent(project, actor, eventType, entityType,
                project.getProjectId(), eventType, Map.of());
    }
}
