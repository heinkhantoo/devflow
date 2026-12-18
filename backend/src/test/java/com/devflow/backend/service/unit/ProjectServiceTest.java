package com.devflow.backend.service.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

import jakarta.persistence.EntityNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devflow.backend.entity.Project;
import com.devflow.backend.entity.ProjectMembership;
import com.devflow.backend.entity.User;
import com.devflow.backend.enums.ProjectRole;
import com.devflow.backend.repository.ProjectMembershipRepository;
import com.devflow.backend.repository.ProjectRepository;
import com.devflow.backend.repository.UserRepository;
import com.devflow.backend.service.ProjectService;
import com.devflow.backend.exception.ResourceAccessDeniedException;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

        @Mock
        private ProjectRepository projectRepository;

        @Mock
        private ProjectMembershipRepository projectMembershipRepository;

        @Mock
        private UserRepository userRepository;

        @InjectMocks
        private ProjectService projectService;

        private User creator;

        @BeforeEach
        void setUp() {
                creator = new User("John Doe", "john@example.com", "hash_password");
        }

        // ---- PROJECT CREATION TESTS ----
        @Test
        void shouldCreateProjectSuccessfully() {
                UUID creatorId = UUID.randomUUID();

                when(userRepository.findById(creatorId))
                                .thenReturn(Optional.of(creator));

                when(projectRepository.save(any(Project.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                Project result = projectService.createProject("Sales",
                                "Sales management project", creatorId);

                assertThat(result).isNotNull();
                assertThat(result.getName()).isEqualTo("Sales");
                assertThat(result.getDescription())
                                .isEqualTo("Sales management project");
                assertThat(result.getOwner()).isSameAs(creator);

                verify(projectRepository).save(any(Project.class));
                verify(projectMembershipRepository)
                                .save(any(ProjectMembership.class));
        }

        @Test
        void shouldCreateOwnerMembership() {
                UUID creatorId = UUID.randomUUID();

                when(userRepository.findById(creatorId))
                                .thenReturn(Optional.of(creator));

                when(projectRepository.save(any(Project.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                projectService.createProject("Sales", null, creatorId);

                verify(projectMembershipRepository).save(
                                argThat(membership -> membership.getUser() == creator
                                                && membership.getRole() == ProjectRole.OWNER));
        }

        @Test
        void shouldThrowExceptionWhenCreatorDoesNotExist() {
                UUID creatorId = UUID.randomUUID();

                when(userRepository.findById(creatorId))
                                .thenReturn(Optional.empty());

                assertThatThrownBy(() -> projectService.createProject("Sales", null,
                                creatorId)).isInstanceOf(
                                                EntityNotFoundException.class)
                                                .hasMessage("Creator not found");

                verify(projectRepository, never()).save(any());
                verify(projectMembershipRepository, never()).save(any());
        }

        @Test
        void shouldNotCreateMembershipWhenProjectSaveFails() {
                UUID creatorId = UUID.randomUUID();

                when(userRepository.findById(creatorId))
                                .thenReturn(Optional.of(creator));

                when(projectRepository.save(any(Project.class)))
                                .thenThrow(new RuntimeException("Database error"));

                assertThatThrownBy(() -> projectService.createProject("Sales", null,
                                creatorId)).isInstanceOf(RuntimeException.class)
                                                .hasMessage("Database error");

                verify(projectMembershipRepository, never()).save(any());
        }
        // ---- END OF PROJECT CREATION TESTS ----

        // ---- RETRIEVE PROJECT BY ID TESTS ----
        @Test
        void shouldGetProjectWhenUserIsMember() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                Project project = new Project("Sales", "Sales project", creator);
                ProjectMembership membership = new ProjectMembership(creator,
                                project, ProjectRole.MEMBER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)).thenReturn(Optional
                                                                .of(membership));

                Project result = projectService.getProjectById(projectId, userId);

                assertThat(result).isSameAs(project);

                verify(projectRepository).findById(projectId);
                verify(projectMembershipRepository)
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId);
        }

        @Test
        void shouldThrowExceptionWhenProjectDoesNotExist() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.empty());

                assertThatThrownBy(() -> projectService.getProjectById(projectId,
                                userId)).isInstanceOf(EntityNotFoundException.class)
                                                .hasMessage("Project not found");

                verifyNoInteractions(projectMembershipRepository);
        }

        @Test
        void shouldThrowExceptionWhenUserIsNotMember() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                Project project = new Project("Sales", "Sales project", creator);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)).thenReturn(
                                                                Optional.empty());

                assertThatThrownBy(() -> projectService.getProjectById(projectId,
                                userId)).isInstanceOf(
                                                ResourceAccessDeniedException.class)
                                                .hasMessage("You are not a member of this project");
        }
        // ---- END OF RETRIEVE PROJECT BY ID TESTS ----

        // ---- RETRIEVE PROEJCTS BY USERID TESTS ----
        @Test
        void shouldReturnAllProjectsForUser() {
                UUID userId = UUID.randomUUID();

                Project project1 = new Project("Sales", "Sales project", creator);
                Project project2 = new Project("CRM", "CRM project", creator);
                Project project3 = new Project("Development", "Development project",
                                creator);

                List<ProjectMembership> memberships = List.of(
                                new ProjectMembership(creator, project1,
                                                ProjectRole.OWNER),
                                new ProjectMembership(creator, project2,
                                                ProjectRole.ADMIN),
                                new ProjectMembership(creator, project3,
                                                ProjectRole.MEMBER));

                when(projectMembershipRepository.findByUser_UserId(userId))
                                .thenReturn(memberships);

                List<Project> result = projectService.getUserProjects(userId);

                assertThat(result).hasSize(3).containsExactly(project1, project2,
                                project3);

                verify(projectMembershipRepository).findByUser_UserId(userId);
        }

        @Test
        void shouldReturnEmptyListWhenUserHasNoProjects() {
                UUID userId = UUID.randomUUID();

                when(projectMembershipRepository.findByUser_UserId(userId))
                                .thenReturn(List.of());

                List<Project> result = projectService.getUserProjects(userId);

                assertThat(result).isEmpty();
        }

        @Test
        void shouldReturnOnlyProjectsWhereUserIsMember() {
                UUID userId = UUID.randomUUID();

                Project project1 = new Project("Sales", "Sales project", creator);
                Project project2 = new Project("CRM", "CRM project", creator);
                Project unrelatedProject = new Project("Inventory",
                                "Inventory project", creator);

                when(projectMembershipRepository.findByUser_UserId(userId))
                                .thenReturn(List.of(new ProjectMembership(creator,
                                                project1, ProjectRole.MEMBER),
                                                new ProjectMembership(creator,
                                                                project2,
                                                                ProjectRole.ADMIN)));

                List<Project> result = projectService.getUserProjects(userId);

                assertThat(result).containsExactly(project1, project2)
                                .doesNotContain(unrelatedProject);
        }
        // ---- END OF RETRIEVE PROEJCTS BY USERID TESTS ----

        // ---- PROJECT UPDATE TESTS ----
        @Test
        void shouldAllowOwnerToUpdateProject() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                Project project = new Project("Old name", "Old description",
                                creator);
                ProjectMembership membership = new ProjectMembership(creator,
                                project, ProjectRole.OWNER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)).thenReturn(Optional
                                                                .of(membership));

                Project result = projectService.updateProject(projectId, userId,
                                "New name", "New description");

                assertThat(result.getName()).isEqualTo("New name");
                assertThat(result.getDescription()).isEqualTo("New description");
        }

        @Test
        void shouldAllowAdminToUpdateProject() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                Project project = new Project("Old name", "Old description",
                                creator);
                ProjectMembership membership = new ProjectMembership(creator,
                                project, ProjectRole.ADMIN);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)).thenReturn(Optional
                                                                .of(membership));

                Project result = projectService.updateProject(projectId, userId,
                                "Updated name", "Updated description");

                assertThat(result.getName()).isEqualTo("Updated name");
                assertThat(result.getDescription()).isEqualTo("Updated description");
        }

        @Test
        void shouldRejectMemberUpdatingProject() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                Project project = new Project("Sales", "Sales project", creator);
                ProjectMembership membership = new ProjectMembership(creator,
                                project, ProjectRole.MEMBER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)).thenReturn(Optional
                                                                .of(membership));

                assertThatThrownBy(() -> projectService.updateProject(projectId,
                                userId, "New name", "New description")).isInstanceOf(
                                                ResourceAccessDeniedException.class)
                                                .hasMessage("You do not have permission to update this project");

                assertThat(project.getName()).isEqualTo("Sales");
        }

        @Test
        void shouldThrowExceptionWhenProjectUpdatedDoesNotExist() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.empty());

                assertThatThrownBy(() -> projectService.updateProject(projectId,
                                userId, "New name", "New description")).isInstanceOf(
                                                EntityNotFoundException.class)
                                                .hasMessage("Project not found");

                verifyNoInteractions(projectMembershipRepository);
        }

        @Test
        void shouldRejectNonMemberUpdatingProject() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                Project project = new Project("Sales", "Sales project", creator);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)).thenReturn(
                                                                Optional.empty());

                assertThatThrownBy(() -> projectService.updateProject(projectId,
                                userId, "New name", "New description")).isInstanceOf(
                                                ResourceAccessDeniedException.class)
                                                .hasMessage("You are not a member of this project");
        }

        @Test
        void shouldRejectUpdatingArchivedProject() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                Project project = new Project("Sales", "Sales project", creator);
                project.archive();

                ProjectMembership membership = new ProjectMembership(creator,
                                project, ProjectRole.OWNER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)).thenReturn(Optional
                                                                .of(membership));

                assertThatThrownBy(() -> projectService.updateProject(projectId,
                                userId, "New name", "New description")).isInstanceOf(
                                                ResourceAccessDeniedException.class)
                                                .hasMessage("Archived projects cannot be updated");
        }
        // ---- END OF PROJECT UPDATE TESTS ----

        // ---- PROJECT ARCHIVE TESTS ----
        @Test
        void shouldAllowOwnerToArchiveProject() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                Project project = new Project("Sales", "Sales project", creator);
                ProjectMembership membership = new ProjectMembership(creator,
                                project, ProjectRole.OWNER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)).thenReturn(Optional
                                                                .of(membership));

                projectService.archiveProject(projectId, userId);

                assertThat(project.getArchivedAt()).isNotNull();
        }

        @Test
        void shouldRejectAdminArchivingProject() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                Project project = new Project("Sales", "Sales project", creator);
                ProjectMembership membership = new ProjectMembership(creator,
                                project, ProjectRole.ADMIN);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)).thenReturn(Optional
                                                                .of(membership));

                assertThatThrownBy(() -> projectService.archiveProject(projectId,
                                userId)).isInstanceOf(
                                                ResourceAccessDeniedException.class)
                                                .hasMessage("Only the project owner can archive this project");

                assertThat(project.getArchivedAt()).isNull();
        }

        @Test
        void shouldRejectMemberArchivingProject() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                Project project = new Project("Sales", "Sales project", creator);
                ProjectMembership membership = new ProjectMembership(creator,
                                project, ProjectRole.MEMBER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)).thenReturn(Optional
                                                                .of(membership));

                assertThatThrownBy(() -> projectService.archiveProject(projectId,
                                userId)).isInstanceOf(
                                                ResourceAccessDeniedException.class)
                                                .hasMessage("Only the project owner can archive this project");
        }

        @Test
        void shouldRejectNonMemberArchivingProject() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                Project project = new Project("Sales", "Sales project", creator);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)).thenReturn(
                                                                Optional.empty());

                assertThatThrownBy(() -> projectService.archiveProject(projectId,
                                userId)).isInstanceOf(
                                                ResourceAccessDeniedException.class)
                                                .hasMessage("You are not a member of this project");
        }

        @Test
        void shouldThrowExceptionWhenProjectDoesNotExistForArchiving() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.empty());

                assertThatThrownBy(() -> projectService.archiveProject(projectId,
                                userId)).isInstanceOf(EntityNotFoundException.class)
                                                .hasMessage("Project not found");

                verifyNoInteractions(projectMembershipRepository);
        }

        @Test
        void shouldRejectArchivingAlreadyArchivedProject() {
                UUID projectId = UUID.randomUUID();
                UUID userId = UUID.randomUUID();

                Project project = new Project("Sales", "Sales project", creator);
                project.archive();

                ProjectMembership membership = new ProjectMembership(creator,
                                project, ProjectRole.OWNER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)).thenReturn(Optional
                                                                .of(membership));

                assertThatThrownBy(() -> projectService.archiveProject(projectId,
                                userId)).isInstanceOf(
                                                ResourceAccessDeniedException.class)
                                                .hasMessage("Project is already archived");
        }
        // ---- END OF PROEJCT ARCHIE TESTS ----
}
