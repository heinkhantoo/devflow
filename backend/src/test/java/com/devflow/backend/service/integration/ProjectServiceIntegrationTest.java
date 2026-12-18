package com.devflow.backend.service.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;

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
import com.devflow.backend.enums.ProjectRole;
import com.devflow.backend.exception.ResourceAccessDeniedException;
import com.devflow.backend.repository.ProjectMembershipRepository;
import com.devflow.backend.repository.ProjectRepository;
import com.devflow.backend.repository.UserRepository;
import com.devflow.backend.service.ProjectService;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({ JpaAuditingConfig.class, ProjectService.class })
class ProjectServiceIntegrationTest {

        @Autowired
        private ProjectService projectService;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private ProjectRepository projectRepository;

        @Autowired
        private ProjectMembershipRepository projectMembershipRepository;

        // ---- PROJECT CREATION TESTS ----
        @Test
        void shouldCreateProjectAndOwnerMembership() {

                User creator = userRepository.saveAndFlush(new User("John Doe",
                                "john.integration@example.com", "hash_password"));

                Project result = projectService.createProject("Sales",
                                "Sales management project", creator.getUserId());

                assertThat(result.getProjectId()).isNotNull();

                Project createdProject = projectRepository
                                .findById(result.getProjectId()).orElseThrow();

                assertThat(createdProject.getName()).isEqualTo("Sales");
                assertThat(createdProject.getOwner().getUserId())
                                .isEqualTo(creator.getUserId());

                ProjectMembership membership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(
                                                createdProject.getProjectId(),
                                                creator.getUserId())
                                .orElseThrow();

                assertThat(membership.getRole()).isEqualTo(ProjectRole.OWNER);
        }
        // ---- END OF PROJECT CREATION TESTS ----

        // ---- RETRIEVE PROJECT BY ID TESTS ----
        @Test
        void shouldRetrieveProjectWhenUserIsMember() {
                User creator = userRepository.saveAndFlush(new User("John Doe",
                                "john.retrieve@example.com", "hash"));

                Project project = projectService.createProject("Sales",
                                "Sales project", creator.getUserId());

                Project result = projectService.getProjectById(
                                project.getProjectId(), creator.getUserId());

                assertThat(result.getProjectId()).isEqualTo(project.getProjectId());
                assertThat(result.getName()).isEqualTo("Sales");
        }

        @Test
        void shouldRejectProjectRetrievalWhenUserIsNotMember() {
                User creator = userRepository.saveAndFlush(new User("John Doe",
                                "john.owner@example.com", "hash"));

                User outsider = userRepository.saveAndFlush(new User("Jane Doe",
                                "jane.outsider@example.com", "hash"));

                Project project = projectService.createProject("Sales",
                                "Sales project", creator.getUserId());

                assertThatThrownBy(() -> projectService.getProjectById(project
                                .getProjectId(), outsider.getUserId())).isInstanceOf(
                                                ResourceAccessDeniedException.class)
                                                .hasMessage("You are not a member of this project");
        }
        // ---- END OF RETRIEVE PROJECT BY ID TESTS ----

        // ---- RETRIEVE PROEJCTS BY USERID TESTS ----
        @Test
        void shouldRetrieveAllProjectsForUser() {
                User owner1 = userRepository.saveAndFlush(
                                new User("Owner One", "owner1@example.com", "hash"));

                User owner2 = userRepository.saveAndFlush(
                                new User("Owner Two", "owner2@example.com", "hash"));

                User member = userRepository.saveAndFlush(
                                new User("Member", "member@example.com", "hash"));

                Project project1 = projectService.createProject("Sales",
                                "Sales project", owner1.getUserId());

                Project project2 = projectService.createProject("Marketing",
                                "Marketing project", owner2.getUserId());

                projectMembershipRepository.saveAndFlush(new ProjectMembership(
                                member, project1, ProjectRole.MEMBER));

                projectMembershipRepository.saveAndFlush(new ProjectMembership(
                                member, project2, ProjectRole.ADMIN));

                List<Project> result = projectService
                                .getUserProjects(member.getUserId());

                assertThat(result).extracting(project -> project.getName())
                                .containsExactlyInAnyOrder("Sales", "Marketing");
        }

        @Test
        void shouldReturnEmptyListWhenUserHasNoProjects() {
                User user = userRepository.saveAndFlush(new User("John Doe",
                                "john.empty@example.com", "hash"));

                List<Project> result = projectService
                                .getUserProjects(user.getUserId());

                assertThat(result).isEmpty();
        }
        // ---- END OF RETRIEVE PROEJCTS BY USERID TESTS ----

        // ---- PROJECT UPDATE TESTS ----
        @Test
        void shouldUpdateProjectAsOwner() {
                User owner = userRepository.saveAndFlush(new User("Owner",
                                "owner.update@example.com", "hash"));

                Project project = projectService.createProject("Old name",
                                "Old description", owner.getUserId());

                Project result = projectService.updateProject(project.getProjectId(),
                                owner.getUserId(), "New name", "New description");

                assertThat(result.getName()).isEqualTo("New name");
                assertThat(result.getDescription()).isEqualTo("New description");
        }

        @Test
        void shouldUpdateProjectAsAdmin() {
                User owner = userRepository.saveAndFlush(new User("Owner",
                                "owner.admin@example.com", "hash"));

                User admin = userRepository.saveAndFlush(new User("Admin",
                                "admin.update@example.com", "hash"));

                Project project = projectService.createProject("Old name",
                                "Old description", owner.getUserId());

                projectMembershipRepository.saveAndFlush(new ProjectMembership(admin,
                                project, ProjectRole.ADMIN));

                Project result = projectService.updateProject(project.getProjectId(),
                                admin.getUserId(), "Updated by admin",
                                "Updated description");

                assertThat(result.getName()).isEqualTo("Updated by admin");
        }

        @Test
        void shouldRejectProjectUpdateByMember() {
                User owner = userRepository.saveAndFlush(new User("Owner",
                                "owner.member@example.com", "hash"));

                User member = userRepository.saveAndFlush(new User("Member",
                                "member.update@example.com", "hash"));

                Project project = projectService.createProject("Sales",
                                "Sales project", owner.getUserId());

                projectMembershipRepository.saveAndFlush(new ProjectMembership(
                                member, project, ProjectRole.MEMBER));

                assertThatThrownBy(() -> projectService.updateProject(
                                project.getProjectId(), member.getUserId(),
                                "Changed name", "Changed description")).isInstanceOf(
                                                ResourceAccessDeniedException.class);
        }

        @Test
        void shouldRejectUpdatingArchivedProject() {
                User owner = userRepository.saveAndFlush(new User("Owner",
                                "owner.archived@example.com", "hash"));

                Project project = projectService.createProject("Sales",
                                "Sales project", owner.getUserId());

                project.archive();

                assertThatThrownBy(() -> projectService.updateProject(
                                project.getProjectId(), owner.getUserId(),
                                "New name", "New description")).isInstanceOf(
                                                ResourceAccessDeniedException.class);
        }
        // ---- END OF PROJECT UPDATE TESTS ----

        // ---- PROJECT ARCHIVE TESTS ----
        @Test
        void shouldArchiveProjectAsOwner() {
                User owner = userRepository.saveAndFlush(new User("Owner",
                                "owner.archive@example.com", "hash"));

                Project project = projectService.createProject("Sales",
                                "Sales project", owner.getUserId());

                projectService.archiveProject(project.getProjectId(),
                                owner.getUserId());

                Project archivedProject = projectRepository
                                .findById(project.getProjectId()).orElseThrow();

                assertThat(archivedProject.getArchivedAt()).isNotNull();
        }

        @Test
        void shouldRejectAdminArchivingProject() {
                User owner = userRepository.saveAndFlush(new User("Owner",
                                "owner.archive.admin@example.com", "hash"));

                User admin = userRepository.saveAndFlush(new User("Admin",
                                "admin.archive@example.com", "hash"));

                Project project = projectService.createProject("Sales",
                                "Sales project", owner.getUserId());

                projectMembershipRepository.saveAndFlush(new ProjectMembership(admin,
                                project, ProjectRole.ADMIN));

                assertThatThrownBy(() -> projectService.archiveProject(project
                                .getProjectId(), admin.getUserId())).isInstanceOf(
                                                ResourceAccessDeniedException.class);
        }

        @Test
        void shouldRejectMemberArchivingProject() {
                User owner = userRepository.saveAndFlush(new User("Owner",
                                "owner.archive.member@example.com", "hash"));

                User member = userRepository.saveAndFlush(new User("Member",
                                "member.archive@example.com", "hash"));

                Project project = projectService.createProject("Sales",
                                "Sales project", owner.getUserId());

                projectMembershipRepository.saveAndFlush(new ProjectMembership(
                                member, project, ProjectRole.MEMBER));

                assertThatThrownBy(() -> projectService.archiveProject(project
                                .getProjectId(), member.getUserId())).isInstanceOf(
                                                ResourceAccessDeniedException.class);
        }

        @Test
        void shouldKeepArchivedProjectInDatabase() {
                User owner = userRepository.saveAndFlush(new User("Owner",
                                "owner.archive.persist@example.com", "hash"));

                Project project = projectService.createProject("Sales",
                                "Sales project", owner.getUserId());

                UUID projectId = project.getProjectId();

                projectService.archiveProject(projectId, owner.getUserId());

                assertThat(projectRepository.findById(projectId)).isPresent();
        }

        @Test
        void shouldKeepMembershipAfterArchivingProject() {
                User owner = userRepository.saveAndFlush(new User("Owner",
                                "owner.archive.membership@example.com", "hash"));

                Project project = projectService.createProject("Sales",
                                "Sales project", owner.getUserId());

                UUID projectId = project.getProjectId();

                projectService.archiveProject(projectId, owner.getUserId());

                assertThat(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                owner.getUserId())).isPresent();
        }
        // ---- END OF PROEJCT ARCHIVE TESTS ----
}
