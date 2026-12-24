package com.devflow.backend.service.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import com.devflow.backend.exception.ResourceAccessDeniedException;
import com.devflow.backend.repository.ProjectMembershipRepository;
import com.devflow.backend.repository.ProjectRepository;
import com.devflow.backend.repository.UserRepository;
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
}
