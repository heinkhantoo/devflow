
package com.devflow.backend.service;

import java.util.UUID;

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

    @Transactional
    public Project createProject(String name, String description, UUID creatorId) {

        User creator = userRepository.findById(creatorId)
                .orElseThrow(() -> new EntityNotFoundException("Creator not found"));

        Project project = new Project(name, description, creator);

        Project savedProject = projectRepository.save(project);

        ProjectMembership ownerMembership = new ProjectMembership(creator,
                savedProject, ProjectRole.OWNER);

        projectMembershipRepository.save(ownerMembership);

        return savedProject;
    }
}
