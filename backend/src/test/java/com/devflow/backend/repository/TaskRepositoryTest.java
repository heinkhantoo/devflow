
package com.devflow.backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import com.devflow.backend.config.JpaAuditingConfig;
import com.devflow.backend.entity.Project;
import com.devflow.backend.entity.ProjectMembership;
import com.devflow.backend.entity.Task;
import com.devflow.backend.entity.User;
import com.devflow.backend.enums.ProjectRole;
import com.devflow.backend.enums.TaskPriority;
import com.devflow.backend.enums.TaskStatus;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
class TaskRepositoryTest {

        @Autowired
        private TaskRepository taskRepository;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private ProjectRepository projectRepository;

        @Autowired
        private ProjectMembershipRepository projectMembershipRepository;

        @Test
        void shouldFindTasksByProjectId() {
                User owner = userRepository.save(new User("John Doe",
                                "john@example.com", "hash_password"));

                Project project = projectRepository
                                .save(new Project("Sales", null, owner));

                Task task1 = createTask(project, owner, "Task 1");
                Task task2 = createTask(project, owner, "Task 2");

                taskRepository.saveAll(List.of(task1, task2));

                List<Task> result = taskRepository
                                .findByProject_ProjectId(project.getProjectId());

                assertThat(result).hasSize(2);
                assertThat(result).allSatisfy(
                                task -> assertThat(task.getProject().getProjectId())
                                                .isEqualTo(project.getProjectId()));
        }

        @Test
        void shouldFindTasksByProjectIdAndStatus() {
                User owner = userRepository.save(new User("John Doe",
                                "john@example.com", "hash_password"));

                Project project = projectRepository
                                .save(new Project("Sales", null, owner));

                Task todo = createTask(project, owner, "Task 1");

                Task inProgress = createTask(project, owner, "Task 2");
                inProgress.changeStatus(TaskStatus.IN_PROGRESS);

                taskRepository.saveAll(List.of(todo, inProgress));

                List<Task> result = taskRepository.findByProject_ProjectIdAndStatus(
                                project.getProjectId(), TaskStatus.TODO);

                assertThat(result).hasSize(1);
                assertThat(result.get(0).getStatus()).isEqualTo(TaskStatus.TODO);
        }

        @Test
        void shouldFindTasksByAssigneeId() {
                User owner = userRepository.save(new User("John Doe",
                                "john@example.com", "hash_password"));

                User assignee = userRepository.save(new User("Jane Doe",
                                "jane@example.com", "hash_password"));

                Project project = projectRepository
                                .save(new Project("Sales", null, owner));

                projectMembershipRepository.save(new ProjectMembership(assignee,
                                project, ProjectRole.MEMBER));

                Task assignedTask = createTask(project, owner, "Task1");
                assignedTask.assignTo(assignee);

                Task unassignedTask = createTask(project, owner, "Task2");

                taskRepository.saveAll(List.of(assignedTask, unassignedTask));

                List<Task> result = taskRepository
                                .findByAssignee_UserId(assignee.getUserId());

                assertThat(result).hasSize(1);
                assertThat(result.get(0).getTitle()).isEqualTo("Task1");
        }

        @Test
        void shouldReturnTasksInPages() {
                User owner = userRepository.save(new User("John Doe",
                                "john@example.com", "hash_password"));

                Project project = projectRepository
                                .save(new Project("Sales", null, owner));

                taskRepository.saveAll(List.of(createTask(project, owner, "Task 1"),
                                createTask(project, owner, "Task 2"),
                                createTask(project, owner, "Task 3")));

                Page<Task> result = taskRepository.findByProject_ProjectId(
                                project.getProjectId(), PageRequest.of(0, 2));

                assertThat(result.getContent()).hasSize(2);
                assertThat(result.getTotalElements()).isEqualTo(3);
                assertThat(result.getTotalPages()).isEqualTo(2);
        }

        // ---- TEST CASE FOR CUSTOM QUERY ----
        @Test
        void shouldFindOverdueTasks() {
                User owner = userRepository.save(new User("John Doe",
                                "john@example.com", "hash_password"));

                Project project = projectRepository
                                .save(new Project("Sales", null, owner));

                Project anotherProject = projectRepository
                                .save(new Project("Inventory", null, owner));

                LocalDate today = LocalDate.now();

                Task taskA = new Task(project, owner, "Task A", null,
                                TaskPriority.MEDIUM, today.minusDays(5));

                Task taskB = new Task(project, owner, "Task B", null,
                                TaskPriority.MEDIUM, today.minusDays(2));
                taskB.changeStatus(TaskStatus.IN_PROGRESS);

                Task taskC = new Task(project, owner, "Task C", null,
                                TaskPriority.MEDIUM, today.minusDays(3));
                taskC.changeStatus(TaskStatus.DONE);

                Task taskD = new Task(project, owner, "Task D", null,
                                TaskPriority.MEDIUM, today);

                Task taskE = new Task(project, owner, "Task E", null,
                                TaskPriority.MEDIUM, today.plusDays(1));

                Task taskF = new Task(anotherProject, owner, "Task F", null,
                                TaskPriority.MEDIUM, today.minusDays(4));

                taskRepository.saveAll(
                                List.of(taskA, taskB, taskC, taskD, taskE, taskF));

                List<Task> result = taskRepository.findOverdueTasks(
                                project.getProjectId(), today, TaskStatus.DONE);

                assertThat(result).hasSize(2).extracting(task -> task.getTitle())
                                .containsExactly("Task A", "Task B");
        }

        private Task createTask(Project project, User creator, String title) {
                return new Task(project, creator, title, null, TaskPriority.MEDIUM,
                                null);
        }
}
