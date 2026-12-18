
package com.devflow.backend.service;

import java.util.UUID;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityNotFoundException;

import com.devflow.backend.entity.Project;
import com.devflow.backend.entity.ProjectMembership;
import com.devflow.backend.entity.User;
import com.devflow.backend.enums.ProjectRole;
import com.devflow.backend.repository.ProjectMembershipRepository;
import com.devflow.backend.repository.ProjectRepository;
import com.devflow.backend.repository.UserRepository;
import com.devflow.backend.exception.ResourceAccessDeniedException;

@Service
public class ProjectService {

        private final ProjectRepository projectRepository;
        private final ProjectMembershipRepository projectMembershipRepository;
        private final UserRepository userRepository;

        public ProjectService(ProjectRepository projectRepository,
                        ProjectMembershipRepository projectMembershipRepository,
                        UserRepository userRepository) {
                this.projectRepository = projectRepository;
                this.projectMembershipRepository = projectMembershipRepository;
                this.userRepository = userRepository;
        }

        // ---- PROJECT CREATION ----
        @Transactional
        public Project createProject(String name, String description,
                        UUID creatorId) {

                User creator = userRepository.findById(creatorId)
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Creator not found"));

                Project project = new Project(name, description, creator);

                Project savedProject = projectRepository.save(project);

                ProjectMembership ownerMembership = new ProjectMembership(creator,
                                savedProject, ProjectRole.OWNER);

                projectMembershipRepository.save(ownerMembership);

                return savedProject;
        }

        // ---- PROEJCT RETRIEVAL ----
        @Transactional(readOnly = true)
        public Project getProjectById(UUID projectId, UUID userId) {

                Project project = projectRepository.findById(projectId)
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Project not found"));

                projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)
                                .orElseThrow(() -> new ResourceAccessDeniedException(
                                                "You are not a member of this project"));

                return project;
        }

        @Transactional(readOnly = true)
        public List<Project> getUserProjects(UUID userId) {

                return projectMembershipRepository.findByUser_UserId(userId).stream()
                                .map(membership -> membership.getProject()).toList();

        }

        // ---- PROEJCT UPDATE ----
        @Transactional
        public Project updateProject(UUID projectId, UUID userId, String name,
                        String description) {

                Project project = projectRepository.findById(projectId)
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Project not found"));

                ProjectMembership membership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)
                                .orElseThrow(() -> new ResourceAccessDeniedException(
                                                "You are not a member of this project"));

                if (membership.getRole() != ProjectRole.OWNER
                                && membership.getRole() != ProjectRole.ADMIN) {
                        throw new ResourceAccessDeniedException(
                                        "You do not have permission to update this project");
                }

                if (project.getArchivedAt() != null) {
                        throw new ResourceAccessDeniedException(
                                        "Archived projects cannot be updated");
                }

                project.updateDetails(name, description);

                return project;
        }

        // ---- PROJECT ARCHIVE ----
        @Transactional
        public void archiveProject(UUID projectId, UUID userId) {

                Project project = projectRepository.findById(projectId)
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Project not found"));

                ProjectMembership membership = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(projectId,
                                                userId)
                                .orElseThrow(() -> new ResourceAccessDeniedException(
                                                "You are not a member of this project"));

                if (membership.getRole() != ProjectRole.OWNER) {
                        throw new ResourceAccessDeniedException(
                                        "Only the project owner can archive this project");
                }

                if (project.getArchivedAt() != null) {
                        throw new ResourceAccessDeniedException(
                                        "Project is already archived");
                }

                project.archive();
        }
}
