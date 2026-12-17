
package com.devflow.backend.service.integration;

import static org.assertj.core.api.Assertions.assertThat;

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
}
