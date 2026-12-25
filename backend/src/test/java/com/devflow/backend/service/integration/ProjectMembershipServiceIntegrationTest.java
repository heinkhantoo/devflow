package com.devflow.backend.service.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.devflow.backend.config.JpaAuditingConfig;
import com.devflow.backend.entity.Project;
import com.devflow.backend.entity.ProjectMembership;
import com.devflow.backend.entity.User;
import com.devflow.backend.entity.Task;
import com.devflow.backend.enums.ProjectRole;
import com.devflow.backend.enums.TaskPriority;
import com.devflow.backend.exception.ResourceAccessDeniedException;
import com.devflow.backend.repository.ProjectMembershipRepository;
import com.devflow.backend.repository.ProjectRepository;
import com.devflow.backend.repository.UserRepository;
import com.devflow.backend.repository.TaskRepository;
import com.devflow.backend.service.ProjectMembershipService;

import jakarta.persistence.EntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({ JpaAuditingConfig.class, ProjectMembershipService.class })
public class ProjectMembershipServiceIntegrationTest {

        @Autowired
        private ProjectMembershipService projectMembershipService;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private ProjectRepository projectRepository;

        @Autowired
        private ProjectMembershipRepository projectMembershipRepository;

        @Autowired
        private TaskRepository taskRepository;

        @Autowired
        private EntityManager entityManager;

        // ---- MEMBERSHIP CREATION TESTS ----
        @Test
        void shouldPersistNewProjectMembership() {
                User owner = userRepository.saveAndFlush(
                                new User("Owner", "owner-add@test.com", "hash"));

                User candidate = userRepository.saveAndFlush(new User("Candidate",
                                "candidate-add@test.com", "hash"));

                Project project = projectRepository.saveAndFlush(
                                new Project("Test Project", "Description", owner));

                projectMembershipRepository.saveAndFlush(new ProjectMembership(owner,
                                project, ProjectRole.OWNER));

                ProjectMembership result = projectMembershipService.addUserToProject(
                                owner.getUserId(), candidate.getUserId(),
                                project.getProjectId(), ProjectRole.MEMBER);

                assertThat(result.getMembershipId()).isNotNull();
                assertThat(result.getUser().getUserId())
                                .isEqualTo(candidate.getUserId());
                assertThat(result.getProject().getProjectId())
                                .isEqualTo(project.getProjectId());
                assertThat(result.getRole()).isEqualTo(ProjectRole.MEMBER);

                List<ProjectMembership> memberships = projectMembershipRepository
                                .findByProject_ProjectId(project.getProjectId());

                assertThat(memberships).hasSize(2);
        }

        @Test
        void shouldNotPersistDuplicateMembership() {
                User owner = userRepository.saveAndFlush(new User("Owner",
                                "owner-duplicate@test.com", "hash"));

                User candidate = userRepository.saveAndFlush(new User("Candidate",
                                "candidate-duplicate@test.com", "hash"));

                Project project = projectRepository.saveAndFlush(
                                new Project("Test Project", "Description", owner));

                projectMembershipRepository.saveAndFlush(new ProjectMembership(owner,
                                project, ProjectRole.OWNER));

                projectMembershipRepository.saveAndFlush(new ProjectMembership(
                                candidate, project, ProjectRole.MEMBER));

                assertThatThrownBy(() -> projectMembershipService.addUserToProject(
                                owner.getUserId(), candidate.getUserId(), project
                                                .getProjectId(),
                                ProjectRole.MEMBER)).isInstanceOf(
                                                ResourceAccessDeniedException.class)
                                                .hasMessageContaining(
                                                                "already a member");

                assertThat(projectMembershipRepository
                                .findByProject_ProjectId(project.getProjectId()))
                                                .hasSize(2);
        }
        // ---- END OF MEMBERSHIP CREATION TESTS ----

        // ---- CHANGE MEMBER'S ROLE TESTS ----
        @Test
        void shouldPersistMemberRoleChange() {
                User owner = userRepository.saveAndFlush(
                                new User("Owner", "owner-role@test.com", "hash"));

                User member = userRepository.saveAndFlush(
                                new User("Member", "member-role@test.com", "hash"));

                Project project = projectRepository.saveAndFlush(
                                new Project("Test Project", "Description", owner));

                projectMembershipRepository.saveAndFlush(new ProjectMembership(owner,
                                project, ProjectRole.OWNER));

                projectMembershipRepository.saveAndFlush(new ProjectMembership(
                                member, project, ProjectRole.MEMBER));

                projectMembershipService.changeMemberRole(owner.getUserId(),
                                member.getUserId(), project.getProjectId(),
                                ProjectRole.ADMIN);

                entityManager.flush();
                entityManager.clear();

                ProjectMembership updatedMembership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(
                                                project.getProjectId(),
                                                member.getUserId())
                                .orElseThrow();

                assertThat(updatedMembership.getRole()).isEqualTo(ProjectRole.ADMIN);
        }

        @Test
        void shouldRejectUnchangedRole() {
                User owner = userRepository.saveAndFlush(new User("Owner",
                                "owner-same-role@test.com", "hash"));

                User member = userRepository.saveAndFlush(new User("Member",
                                "member-same-role@test.com", "hash"));

                Project project = projectRepository.saveAndFlush(
                                new Project("Test Project", "Description", owner));

                projectMembershipRepository.saveAndFlush(new ProjectMembership(owner,
                                project, ProjectRole.OWNER));

                projectMembershipRepository.saveAndFlush(new ProjectMembership(
                                member, project, ProjectRole.MEMBER));

                assertThatThrownBy(() -> projectMembershipService.changeMemberRole(
                                owner.getUserId(), member.getUserId(), project
                                                .getProjectId(),
                                ProjectRole.MEMBER)).isInstanceOf(
                                                IllegalArgumentException.class)
                                                .hasMessageContaining(
                                                                "already has this role");
        }
        // ---- END OF CHANGE MEMBER'S ROLE TESTS ----

        // ---- REMOVE MEMBER FROM PROEJCT TESTS ----
        @Test
        void shouldPersistMemberRemoval() {
                User owner = userRepository.saveAndFlush(
                                new User("Owner", "owner-remove@test.com", "hash"));

                User member = userRepository.saveAndFlush(new User("Member",
                                "member-remove@test.com", "hash"));

                Project project = projectRepository.saveAndFlush(
                                new Project("Test Project", "Description", owner));

                projectMembershipRepository.saveAndFlush(new ProjectMembership(owner,
                                project, ProjectRole.OWNER));

                projectMembershipRepository.saveAndFlush(new ProjectMembership(
                                member, project, ProjectRole.MEMBER));

                projectMembershipService.removeMemberFromProject(owner.getUserId(),
                                member.getUserId(), project.getProjectId());

                entityManager.flush();
                entityManager.clear();

                Optional<ProjectMembership> removedMembership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(
                                                project.getProjectId(),
                                                member.getUserId());

                assertThat(removedMembership).isEmpty();

                assertThat(projectMembershipRepository
                                .findByProject_ProjectId(project.getProjectId()))
                                                .hasSize(1);
        }

        // test for user and task foreign key constraint
        @Test
        void shouldUnassignTasksWhenMemberIsRemoved() {
                User owner = userRepository.saveAndFlush(new User("Owner",
                                "owner-unassign@test.com", "hash"));

                User member = userRepository.saveAndFlush(new User("Member",
                                "member-unassign@test.com", "hash"));

                Project project = projectRepository.saveAndFlush(
                                new Project("Test Project", "Description", owner));

                projectMembershipRepository.saveAndFlush(new ProjectMembership(owner,
                                project, ProjectRole.OWNER));

                projectMembershipRepository.saveAndFlush(new ProjectMembership(
                                member, project, ProjectRole.MEMBER));

                Task task = taskRepository.saveAndFlush(new Task(project, owner,
                                "Test task", "Description", TaskPriority.MEDIUM,
                                LocalDate.now().plusDays(3)));

                task.assignTo(member);

                projectMembershipService.removeMemberFromProject(owner.getUserId(),
                                member.getUserId(), project.getProjectId());

                entityManager.flush();
                entityManager.clear();

                Task updatedTask = taskRepository.findById(task.getTaskId())
                                .orElseThrow();

                // assignee in task should be null after member was removed
                assertThat(updatedTask.getAssignee()).isNull();
        }
        // ---- END OF REMOVE MEMBER FROM PROEJCT TESTS ----

        // ---- TRANSFER OWNERSHIP TESTS ----
        @Test
        void shouldPersistOwnershipTransfer() {
                User owner = userRepository
                                .save(new User("Owner", "owner@test.com", "hash"));

                User newOwner = userRepository.save(
                                new User("New Owner", "newowner@test.com", "hash"));

                Project project = projectRepository.save(
                                new Project("Test project", "Description", owner));

                projectMembershipRepository.save(new ProjectMembership(owner,
                                project, ProjectRole.OWNER));

                projectMembershipRepository.save(new ProjectMembership(newOwner,
                                project, ProjectRole.MEMBER));

                projectMembershipService.transferOwnership(owner.getUserId(),
                                newOwner.getUserId(), project.getProjectId());

                entityManager.flush();
                entityManager.clear();

                Project updatedProject = projectRepository
                                .findById(project.getProjectId()).orElseThrow();

                ProjectMembership updatedOldOwnerMembership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(
                                                project.getProjectId(),
                                                owner.getUserId())
                                .orElseThrow();

                ProjectMembership updatedNewOwnerMembership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(
                                                project.getProjectId(),
                                                newOwner.getUserId())
                                .orElseThrow();

                assertThat(updatedProject.getOwner().getUserId())
                                .isEqualTo(newOwner.getUserId());

                assertThat(updatedOldOwnerMembership.getRole())
                                .isEqualTo(ProjectRole.ADMIN);

                assertThat(updatedNewOwnerMembership.getRole())
                                .isEqualTo(ProjectRole.OWNER);
        }
        // ---- END OF TRANSFER OWNERSHIP TESTS ----

}
