package com.devflow.backend.service.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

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
import com.devflow.backend.exception.ResourceAccessDeniedException;
import com.devflow.backend.repository.ProjectMembershipRepository;
import com.devflow.backend.repository.ProjectRepository;
import com.devflow.backend.repository.UserRepository;
import com.devflow.backend.service.ProjectMembershipService;

@ExtendWith(MockitoExtension.class)
class ProjectMembershipServiceTest {
        @Mock
        private ProjectRepository projectRepository;

        @Mock
        private ProjectMembershipRepository projectMembershipRepository;

        @Mock
        private UserRepository userRepository;

        @InjectMocks
        private ProjectMembershipService projectMembershipService;

        private User owner;
        private User admin;
        private User candidate;
        private User member;
        private Project project;

        private UUID projectId;
        private UUID ownerId;
        private UUID adminId;
        private UUID memberId;
        private UUID candidateId;

        @BeforeEach
        void setUp() {
                ownerId = UUID.randomUUID();
                adminId = UUID.randomUUID();
                memberId = UUID.randomUUID();
                candidateId = UUID.randomUUID();
                projectId = UUID.randomUUID();

                owner = new User("Owner", "owner@test.com", "hash");
                admin = new User("Admin", "admin@test.com", "hash");
                candidate = new User("Candidate", "candidate@test.com", "hash");
                member = new User("Member", "member@test.com", "hash");

                project = new Project("DevFlow", "Project management", owner);
        }

        private ProjectMembership createMembership(User user, ProjectRole role) {
                return new ProjectMembership(user, project, role);
        }

        // ---- MEMBERSHIP CREATION TESTS ----
        @Test
        void shouldAddMemberWhenActorIsOwner() {
                ProjectMembership ownerMembership = createMembership(owner,
                                ProjectRole.OWNER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                ownerMembership));

                when(userRepository.findById(candidateId))
                                .thenReturn(Optional.of(candidate));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                candidateId)).thenReturn(
                                                                Optional.empty());

                when(projectMembershipRepository.save(any(ProjectMembership.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                ProjectMembership result = projectMembershipService.addUserToProject(
                                ownerId, candidateId, projectId, ProjectRole.MEMBER);

                assertThat(result.getUser()).isEqualTo(candidate);
                assertThat(result.getProject()).isEqualTo(project);
                assertThat(result.getRole()).isEqualTo(ProjectRole.MEMBER);

                verify(projectMembershipRepository)
                                .save(any(ProjectMembership.class));
        }

        @Test
        void shouldAllowAdminToAddMember() {
                ProjectMembership adminMembership = createMembership(admin,
                                ProjectRole.ADMIN);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                adminId)).thenReturn(Optional.of(
                                                                adminMembership));

                when(userRepository.findById(candidateId))
                                .thenReturn(Optional.of(candidate));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                candidateId)).thenReturn(
                                                                Optional.empty());

                when(projectMembershipRepository.save(any(ProjectMembership.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                ProjectMembership result = projectMembershipService.addUserToProject(
                                adminId, candidateId, projectId, ProjectRole.MEMBER);

                assertThat(result.getUser()).isEqualTo(candidate);
                assertThat(result.getProject()).isEqualTo(project);
                assertThat(result.getRole()).isEqualTo(ProjectRole.MEMBER);

                verify(projectMembershipRepository)
                                .save(any(ProjectMembership.class));
        }

        @Test
        void shouldRejectOwnerRoleWhenAddingMember() {
                assertThatThrownBy(() -> projectMembershipService.addUserToProject(
                                ownerId, candidateId, projectId, ProjectRole.OWNER))
                                                .isInstanceOf(ResourceAccessDeniedException.class)
                                                .hasMessageContaining("OWNER");

                verifyNoInteractions(projectRepository, projectMembershipRepository,
                                userRepository);
        }

        @Test
        void shouldRejectUserWhoIsAlreadyMember() {
                ProjectMembership ownerMembership = createMembership(owner,
                                ProjectRole.OWNER);

                ProjectMembership existingMembership = createMembership(candidate,
                                ProjectRole.MEMBER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                ownerMembership));

                when(userRepository.findById(candidateId))
                                .thenReturn(Optional.of(candidate));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                candidateId)).thenReturn(Optional.of(
                                                                existingMembership));

                assertThatThrownBy(() -> projectMembershipService.addUserToProject(
                                ownerId, candidateId, projectId, ProjectRole.MEMBER))
                                                .isInstanceOf(ResourceAccessDeniedException.class)
                                                .hasMessageContaining(
                                                                "already a member");

                verify(projectMembershipRepository, never()).save(any());
        }

        @Test
        void shouldRejectInactiveUser() {
                candidate.changeActive(false);

                ProjectMembership ownerMembership = createMembership(owner,
                                ProjectRole.OWNER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                ownerMembership));

                when(userRepository.findById(candidateId))
                                .thenReturn(Optional.of(candidate));

                assertThatThrownBy(() -> projectMembershipService.addUserToProject(
                                ownerId, candidateId, projectId, ProjectRole.MEMBER))
                                                .isInstanceOf(ResourceAccessDeniedException.class)
                                                .hasMessageContaining("inactive");

                verify(projectMembershipRepository, never()).save(any());
        }
        // ---- END OF MEMBERSHIP CREATION TESTS ----

        // ---- CHANGE MEMBER'S ROLE TESTS ----
        @Test
        void shouldAllowOwnerToPromoteMemberToAdmin() {
                ProjectMembership ownerMembership = new ProjectMembership(owner,
                                project, ProjectRole.OWNER);

                ProjectMembership targetMembership = new ProjectMembership(member,
                                project, ProjectRole.MEMBER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                ownerMembership));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                memberId)).thenReturn(Optional.of(
                                                                targetMembership));

                ProjectMembership result = projectMembershipService.changeMemberRole(
                                ownerId, memberId, projectId, ProjectRole.ADMIN);

                assertThat(result.getRole()).isEqualTo(ProjectRole.ADMIN);
        }

        @Test
        void shouldAllowOwnerToDemoteAdminToMember() {
                ProjectMembership ownerMembership = new ProjectMembership(owner,
                                project, ProjectRole.OWNER);

                ProjectMembership targetMembership = new ProjectMembership(admin,
                                project, ProjectRole.ADMIN);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                ownerMembership));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                adminId)).thenReturn(Optional.of(
                                                                targetMembership));

                ProjectMembership result = projectMembershipService.changeMemberRole(
                                ownerId, adminId, projectId, ProjectRole.MEMBER);

                assertThat(result.getRole()).isEqualTo(ProjectRole.MEMBER);
        }

        @Test
        void shouldRejectAdminChangingAnotherAdminRole() {
                ProjectMembership actorMembership = new ProjectMembership(admin,
                                project, ProjectRole.ADMIN);

                ProjectMembership targetMembership = new ProjectMembership(owner,
                                project, ProjectRole.ADMIN);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                adminId)).thenReturn(Optional.of(
                                                                actorMembership));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                targetMembership));

                assertThatThrownBy(() -> projectMembershipService.changeMemberRole(
                                adminId, ownerId, projectId, ProjectRole.MEMBER))
                                                .isInstanceOf(ResourceAccessDeniedException.class)
                                                .hasMessageContaining(
                                                                "another admin");
        }

        @Test
        void shouldRejectChangingOwnRole() {
                ProjectMembership ownerMembership = new ProjectMembership(owner,
                                project, ProjectRole.OWNER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                ownerMembership));

                assertThatThrownBy(() -> projectMembershipService.changeMemberRole(
                                ownerId, ownerId, projectId, ProjectRole.ADMIN))
                                                .isInstanceOf(ResourceAccessDeniedException.class)
                                                .hasMessageContaining("own role");
        }

        @Test
        void shouldRejectAssigningOwnerRole() {
                assertThatThrownBy(() -> projectMembershipService.changeMemberRole(
                                ownerId, memberId, projectId, ProjectRole.OWNER))
                                                .isInstanceOf(ResourceAccessDeniedException.class);

                verifyNoInteractions(projectRepository, projectMembershipRepository);
        }
        // ---- END OF CHANGE MEMBER'S ROLE TESTS ----

        // ---- REMOVE MEMBER FROM PROJECT TESTS ----
        @Test
        void shouldAllowOwnerToRemoveMember() {
                ProjectMembership ownerMembership = new ProjectMembership(owner,
                                project, ProjectRole.OWNER);

                ProjectMembership targetMembership = new ProjectMembership(member,
                                project, ProjectRole.MEMBER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                ownerMembership));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                memberId)).thenReturn(Optional.of(
                                                                targetMembership));

                projectMembershipService.removeMemberFromProject(ownerId, memberId,
                                projectId);

                verify(projectMembershipRepository).delete(targetMembership);
        }

        @Test
        void shouldAllowAdminToRemoveMember() {
                ProjectMembership adminMembership = new ProjectMembership(admin,
                                project, ProjectRole.ADMIN);

                ProjectMembership targetMembership = new ProjectMembership(member,
                                project, ProjectRole.MEMBER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                adminId)).thenReturn(Optional.of(
                                                                adminMembership));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                memberId)).thenReturn(Optional.of(
                                                                targetMembership));

                projectMembershipService.removeMemberFromProject(adminId, memberId,
                                projectId);

                verify(projectMembershipRepository).delete(targetMembership);
        }

        @Test
        void shouldRejectMemberTryingToRemoveAnotherMember() {
                ProjectMembership actorMembership = new ProjectMembership(member,
                                project, ProjectRole.MEMBER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                memberId)).thenReturn(Optional.of(
                                                                actorMembership));

                assertThatThrownBy(() -> projectMembershipService
                                .removeMemberFromProject(memberId, adminId,
                                                projectId)).isInstanceOf(
                                                                ResourceAccessDeniedException.class)
                                                                .hasMessageContaining(
                                                                                "Only project owners and admins");

                verify(projectMembershipRepository, never()).delete(any());
        }

        @Test
        void shouldRejectAdminRemovingAnotherAdmin() {
                ProjectMembership actorMembership = new ProjectMembership(admin,
                                project, ProjectRole.ADMIN);

                ProjectMembership targetMembership = new ProjectMembership(owner,
                                project, ProjectRole.ADMIN);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                adminId)).thenReturn(Optional.of(
                                                                actorMembership));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                targetMembership));

                assertThatThrownBy(() -> projectMembershipService
                                .removeMemberFromProject(adminId, ownerId,
                                                projectId)).isInstanceOf(
                                                                ResourceAccessDeniedException.class)
                                                                .hasMessageContaining(
                                                                                "another admin");

                verify(projectMembershipRepository, never()).delete(any());
        }

        @Test
        void shouldRejectRemovingProjectOwner() {
                ProjectMembership actorMembership = new ProjectMembership(admin,
                                project, ProjectRole.ADMIN);

                ProjectMembership targetMembership = new ProjectMembership(owner,
                                project, ProjectRole.OWNER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                adminId)).thenReturn(Optional.of(
                                                                actorMembership));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                targetMembership));

                assertThatThrownBy(() -> projectMembershipService
                                .removeMemberFromProject(adminId, ownerId,
                                                projectId)).isInstanceOf(
                                                                ResourceAccessDeniedException.class)
                                                                .hasMessageContaining(
                                                                                "owner");

                verify(projectMembershipRepository, never()).delete(any());
        }

        @Test
        void shouldRejectSelfRemoval() {
                ProjectMembership ownerMembership = new ProjectMembership(owner,
                                project, ProjectRole.OWNER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                ownerMembership));

                assertThatThrownBy(() -> projectMembershipService
                                .removeMemberFromProject(ownerId, ownerId,
                                                projectId)).isInstanceOf(
                                                                ResourceAccessDeniedException.class)
                                                                .hasMessageContaining(
                                                                                "yourself");

                verify(projectMembershipRepository, never()).delete(any());
        }
        // ---- END OF REMOVE MEMBER FROM PROJECT TESTS ----

        // ---- TRANSFER OWNERSHIP TESTS ----
        @Test
        void shouldTransferOwnershipSuccessfully() {

                ProjectMembership currentOwnerMembership = new ProjectMembership(
                                owner, project, ProjectRole.OWNER);

                ProjectMembership newOwnerMembership = new ProjectMembership(admin,
                                project, ProjectRole.ADMIN);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                currentOwnerMembership));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                adminId)).thenReturn(Optional.of(
                                                                newOwnerMembership));

                projectMembershipService.transferOwnership(ownerId, adminId,
                                projectId);

                assertThat(currentOwnerMembership.getRole())
                                .isEqualTo(ProjectRole.ADMIN);
                assertThat(newOwnerMembership.getRole())
                                .isEqualTo(ProjectRole.OWNER);
                assertThat(project.getOwner()).isEqualTo(admin);
        }

        @Test
        void shouldRejectOwnershipTransferByNonOwner() {
                ProjectMembership actorMembership = new ProjectMembership(admin,
                                project, ProjectRole.ADMIN);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                adminId)).thenReturn(Optional.of(
                                                                actorMembership));

                assertThatThrownBy(() -> projectMembershipService.transferOwnership(
                                adminId, adminId, projectId)).isInstanceOf(
                                                ResourceAccessDeniedException.class);
        }

        @Test
        void shouldRejectTransferToNonMember() {
                ProjectMembership currentOwnerMembership = new ProjectMembership(
                                owner, project, ProjectRole.OWNER);

                when(projectRepository.findById(projectId))
                                .thenReturn(Optional.of(project));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                ownerId)).thenReturn(Optional.of(
                                                                currentOwnerMembership));

                when(projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                adminId)).thenReturn(
                                                                Optional.empty());

                assertThatThrownBy(() -> projectMembershipService.transferOwnership(
                                ownerId, adminId, projectId)).isInstanceOf(
                                                ResourceAccessDeniedException.class);
        }
        // ---- END OF TRANSFER OWNERSHIP TESTS ----

}
