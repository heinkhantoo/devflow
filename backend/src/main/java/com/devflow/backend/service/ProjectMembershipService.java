package com.devflow.backend.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.devflow.backend.entity.Project;
import com.devflow.backend.entity.ProjectMembership;
import com.devflow.backend.entity.User;
import com.devflow.backend.enums.ProjectRole;
import com.devflow.backend.exception.ResourceAccessDeniedException;
import com.devflow.backend.repository.ProjectMembershipRepository;
import com.devflow.backend.repository.ProjectRepository;
import com.devflow.backend.repository.UserRepository;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;

@Service
public class ProjectMembershipService {

        private final ProjectMembershipRepository projectMembershipRepository;
        private final UserRepository userRepository;
        private final ProjectRepository projectRepository;

        public ProjectMembershipService(
                        ProjectMembershipRepository projectMembershipRepository,
                        ProjectRepository projectRepository,
                        UserRepository userRepository) {
                this.projectMembershipRepository = projectMembershipRepository;
                this.projectRepository = projectRepository;
                this.userRepository = userRepository;
        }

        // ---- MEMBER ADDITION ----
        @Transactional
        public ProjectMembership addUserToProject(UUID actorId, UUID userId,
                        UUID projectId, ProjectRole role) {
                if (role == null) {
                        throw new IllegalArgumentException(
                                        "Project role cannot be null");
                }

                if (role == ProjectRole.OWNER) {
                        throw new ResourceAccessDeniedException(
                                        "A new member cannot be assigned the OWNER role");
                }

                Project project = projectRepository.findById(projectId)
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Project not found"));

                ProjectMembership actorMembership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                actorId)
                                .orElseThrow(() -> new ResourceAccessDeniedException(
                                                "You are not a member of this project"));

                if (actorMembership.getRole() != ProjectRole.OWNER
                                && actorMembership.getRole() != ProjectRole.ADMIN) {
                        throw new ResourceAccessDeniedException(
                                        "Only project owners and admins can add members");
                }

                if (project.getArchivedAt() != null) {
                        throw new ResourceAccessDeniedException(
                                        "Cannot add members to an archived project");
                }

                User user = userRepository.findById(userId).orElseThrow(
                                () -> new EntityNotFoundException("User not found"));

                if (!user.isActive()) {
                        throw new ResourceAccessDeniedException(
                                        "Cannot add an inactive user to the project");
                }

                boolean alreadyMember = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)
                                .isPresent();

                if (alreadyMember) {
                        throw new ResourceAccessDeniedException(
                                        "User is already a member of this project");
                }

                ProjectMembership membership = new ProjectMembership(user, project,
                                role);

                return projectMembershipRepository.save(membership);
        }

        // ---- CHANGE MEMBER ROLE ----
        @Transactional
        public ProjectMembership changeMemberRole(UUID actorId, UUID userId,
                        UUID projectId, ProjectRole role) {

                if (role == null) {
                        throw new IllegalArgumentException(
                                        "Project role cannot be null");
                }

                if (role == ProjectRole.OWNER) {
                        throw new ResourceAccessDeniedException(
                                        "Use ownership transfer to change project owner");
                }

                Project project = projectRepository.findById(projectId)
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Project not found"));

                ProjectMembership actorMembership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                actorId)
                                .orElseThrow(() -> new ResourceAccessDeniedException(
                                                "You are not a member of this project"));

                if (actorMembership.getRole() != ProjectRole.OWNER
                                && actorMembership.getRole() != ProjectRole.ADMIN) {
                        throw new ResourceAccessDeniedException(
                                        "Only project owners and admins can change member roles");
                }

                if (project.getArchivedAt() != null) {
                        throw new ResourceAccessDeniedException(
                                        "Cannot change roles in an archived project");
                }

                if (actorId.equals(userId)) {
                        throw new ResourceAccessDeniedException(
                                        "You cannot change your own role");
                }

                ProjectMembership userMembership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)
                                .orElseThrow(() -> new ResourceAccessDeniedException(
                                                "User is not a member of this project"));

                if (userMembership.getRole() == role) {
                        throw new IllegalArgumentException(
                                        "User already has this role");
                }

                // Admin cannot change another admin's role
                if (actorMembership.getRole() == ProjectRole.ADMIN
                                && userMembership.getRole() == ProjectRole.ADMIN) {
                        throw new ResourceAccessDeniedException(
                                        "Admins cannot change another admin's role");
                }

                userMembership.changeRole(role);

                return userMembership;
        }

        // ---- REMOVE MEMBER FROM PROJECT ----
        @Transactional
        public void removeMemberFromProject(UUID actorId, UUID userId,
                        UUID projectId) {

                Project project = projectRepository.findById(projectId)
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Project not found"));

                ProjectMembership actorMembership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                actorId)
                                .orElseThrow(() -> new ResourceAccessDeniedException(
                                                "You are not a member of this project"));

                if (actorMembership.getRole() != ProjectRole.OWNER
                                && actorMembership.getRole() != ProjectRole.ADMIN) {
                        throw new ResourceAccessDeniedException(
                                        "Only project owners and admins can remove members");
                }

                if (project.getArchivedAt() != null) {
                        throw new ResourceAccessDeniedException(
                                        "Cannot remove members from an archived project");
                }

                if (actorId.equals(userId)) {
                        throw new ResourceAccessDeniedException(
                                        "You cannot remove yourself from the project");
                }

                ProjectMembership targetMembership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)
                                .orElseThrow(() -> new ResourceAccessDeniedException(
                                                "User is not a member of this project"));

                // Prevent removing the owner
                if (targetMembership.getRole() == ProjectRole.OWNER) {
                        throw new ResourceAccessDeniedException(
                                        "The project owner cannot be removed");
                }

                // Admin cannot remove another admin
                if (actorMembership.getRole() == ProjectRole.ADMIN
                                && targetMembership.getRole() == ProjectRole.ADMIN) {
                        throw new ResourceAccessDeniedException(
                                        "Admins cannot remove another admin");
                }

                projectMembershipRepository.delete(targetMembership);
        }

        // ---- TRANSFER OWNERSHIP ----
        @Transactional
        public void transferOwnership(UUID actorId, UUID newOwnerId,
                        UUID projectId) {

                Project project = projectRepository.findById(projectId)
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Project not found"));

                if (project.getArchivedAt() != null) {
                        throw new IllegalStateException(
                                        "Cannot transfer ownership of an archived project");
                }

                ProjectMembership currentOwnerMembership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                actorId)
                                .orElseThrow(() -> new ResourceAccessDeniedException(
                                                "You are not a member of this project"));

                if (currentOwnerMembership.getRole() != ProjectRole.OWNER) {
                        throw new ResourceAccessDeniedException(
                                        "Only the current owner can transfer project ownership");
                }

                if (actorId.equals(newOwnerId)) {
                        throw new IllegalArgumentException(
                                        "You are already the project owner");
                }

                ProjectMembership newOwnerMembership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                newOwnerId)
                                .orElseThrow(() -> new ResourceAccessDeniedException(
                                                "The new owner must already be a project member"));

                if (newOwnerMembership.getRole() == ProjectRole.OWNER) {
                        throw new IllegalStateException(
                                        "The selected member is already an owner");
                }

                // Demote the current owner first.
                currentOwnerMembership.changeRole(ProjectRole.ADMIN);

                // Promote the selected member.
                newOwnerMembership.changeRole(ProjectRole.OWNER);

                // Update projects.owner_id.
                project.transferOwnership(newOwnerMembership.getUser());
        }

}
