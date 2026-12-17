package com.devflow.backend.service.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;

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
}
