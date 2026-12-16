package com.devflow.backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.devflow.backend.config.JpaAuditingConfig;
import com.devflow.backend.entity.Invitation;
import com.devflow.backend.entity.Project;
import com.devflow.backend.entity.User;
import com.devflow.backend.enums.InvitationStatus;
import com.devflow.backend.enums.ProjectRole;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
class InvitationRepositoryTest {

    @Autowired
    private InvitationRepository invitationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Test
    void shouldFindInvitationsByProjectIdAndStatus() {
        User user = userRepository
                .save(new User("John Doe", "john@example.com", "hash_password"));

        Project project = projectRepository.save(new Project("Sales", null, user));

        Invitation pending = new Invitation(project, user, "jane@example.com",
                "token_hash_1", ProjectRole.MEMBER, Instant.now().plusSeconds(3600));

        Invitation anotherPending = new Invitation(project, user, "alex@example.com",
                "token_hash_2", ProjectRole.ADMIN, Instant.now().plusSeconds(3600));

        Invitation rejected = new Invitation(project, user, "sam@example.com",
                "token_hash_3", ProjectRole.MEMBER, Instant.now().plusSeconds(3600));
        rejected.reject();

        invitationRepository.saveAll(List.of(pending, anotherPending, rejected));

        List<Invitation> result = invitationRepository
                .findByProject_ProjectIdAndStatus(project.getProjectId(),
                        InvitationStatus.PENDING);

        assertThat(result).hasSize(2);
        assertThat(result)
                .allSatisfy(invitation -> assertThat(invitation.getStatus())
                        .isEqualTo(InvitationStatus.PENDING));
    }

    @Test
    void shouldFindInvitationByTokenHash() {
        User user = userRepository
                .save(new User("John Doe", "john@example.com", "hash_password"));

        Project project = projectRepository.save(new Project("Sales", null, user));

        Invitation invitation = new Invitation(project, user, "jane@example.com",
                "unique_token_hash", ProjectRole.MEMBER,
                Instant.now().plusSeconds(3600));

        invitationRepository.save(invitation);

        Optional<Invitation> result = invitationRepository
                .findByTokenHash("unique_token_hash");

        assertThat(result).isPresent();
        assertThat(result.get().getInviteeEmail()).isEqualTo("jane@example.com");
    }
}
