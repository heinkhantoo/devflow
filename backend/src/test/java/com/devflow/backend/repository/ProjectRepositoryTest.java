package com.devflow.backend.repository;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.devflow.backend.config.JpaAuditingConfig;
import com.devflow.backend.entity.Project;
import com.devflow.backend.entity.User;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
public class ProjectRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Test
    void shouldFindProjectsByOwnerId() {

        User user = new User("John Doe", "john@example.com", "hash_password");
        User user2 = new User("John Smith", "johns@example.com", "hash_password");

        userRepository.save(user);
        userRepository.save(user2);

        Project project = new Project("Sales", null, user);
        Project project2 = new Project("Inventory", null, user);
        Project project3 = new Project("CRM", null, user2);

        projectRepository.save(project);
        projectRepository.save(project2);
        projectRepository.save(project3);

        List<Project> projectResult = projectRepository
                .findByOwner_UserId(user.getUserId());

        assertThat(projectResult).hasSize(2);
        assertThat(projectResult)
                .allSatisfy(p -> assertThat(p.getOwner().getUserId())
                        .isEqualTo(user.getUserId()));
    }

    @Test
    void shouldReturnEmptyListWhenOwnerHasNoProjects() {

        User user = new User("Hansolo", "hansolo@example.com", "hash_password");

        userRepository.save(user);

        List<Project> result = projectRepository
                .findByOwner_UserId(user.getUserId());

        assertThat(result).isEmpty();
    }

}
