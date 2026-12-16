package com.devflow.backend.repository;

import java.util.Optional;
import java.util.List;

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

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
public class ProjectMembershipRepositoryTest {

        @Autowired
        private ProjectMembershipRepository projectMembershipRepository;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private ProjectRepository projectRepository;

        @Test
        void shouldFindMembershipByProjectIdAndUserId() {
                User user = new User("John Doe", "john@example.com",
                                "hash_password");
                userRepository.save(user);

                Project project = new Project("Sales", null, user);
                projectRepository.save(project);

                ProjectMembership membership = new ProjectMembership(user, project,
                                ProjectRole.OWNER);
                projectMembershipRepository.save(membership);

                Optional<ProjectMembership> result = projectMembershipRepository
                                .findByProject_ProjectIdAndUser_UserId(
                                                project.getProjectId(),
                                                user.getUserId());

                assertThat(result).isPresent();

                ProjectMembership found = result.orElseThrow();

                assertThat(found.getUser().getUserId()).isEqualTo(user.getUserId());
                assertThat(found.getProject().getProjectId())
                                .isEqualTo(project.getProjectId());
                assertThat(found.getRole()).isEqualTo(ProjectRole.OWNER);
        }

        @Test
        void shouldFindMembershipByProjectId() {
                User user = new User("John Doe", "john@example.com",
                                "hash_password");
                User user2 = new User("John Smith", "johns@example.com",
                                "hash_password");
                userRepository.save(user);
                userRepository.save(user2);

                Project project = new Project("Sales", null, user);
                Project project2 = new Project("Inventory", null, user2);
                projectRepository.save(project);
                projectRepository.save(project2);

                ProjectMembership membership = new ProjectMembership(user, project,
                                ProjectRole.OWNER);
                ProjectMembership membership2 = new ProjectMembership(user2,
                                project2, ProjectRole.OWNER);
                ProjectMembership membership3 = new ProjectMembership(user2, project,
                                ProjectRole.MEMBER);
                projectMembershipRepository.save(membership);
                projectMembershipRepository.save(membership2);
                projectMembershipRepository.save(membership3);

                List<ProjectMembership> result = projectMembershipRepository
                                .findByProject_ProjectId(project.getProjectId());

                assertThat(result).hasSize(2);
                assertThat(result).allSatisfy(
                                pm -> assertThat(pm.getProject().getProjectId())
                                                .isEqualTo(project.getProjectId()));
        }

        @Test
        void shouldFindMembershipByUserId() {
                User user = new User("John Doe", "john@example.com",
                                "hash_password");
                User user2 = new User("John Smith", "johns@example.com",
                                "hash_password");
                userRepository.save(user);
                userRepository.save(user2);

                Project project = new Project("Sales", null, user);
                Project project2 = new Project("Inventory", null, user2);
                projectRepository.save(project);
                projectRepository.save(project2);

                ProjectMembership membership = new ProjectMembership(user, project,
                                ProjectRole.OWNER);
                ProjectMembership membership2 = new ProjectMembership(user2,
                                project2, ProjectRole.OWNER);
                ProjectMembership membership3 = new ProjectMembership(user2, project,
                                ProjectRole.MEMBER);
                projectMembershipRepository.save(membership);
                projectMembershipRepository.save(membership2);
                projectMembershipRepository.save(membership3);

                List<ProjectMembership> result = projectMembershipRepository
                                .findByUser_UserId(user2.getUserId());

                assertThat(result).hasSize(2);
                assertThat(result).allSatisfy(
                                pm -> assertThat(pm.getUser().getUserId())
                                                .isEqualTo(user2.getUserId()));
        }
}
