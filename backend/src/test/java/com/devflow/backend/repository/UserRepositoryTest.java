package com.devflow.backend.repository;

import com.devflow.backend.entity.User;
import java.util.Optional;
import com.devflow.backend.config.JpaAuditingConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
public class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldFindUserByEmail() {

        User user = new User("Hansolo", "hansolo@example.com", "test-password-hash");

        userRepository.save(user);

        Optional<User> result = userRepository
                .findByEmailIgnoreCase("hansolo@example.com");

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("Hansolo");
        assertThat(result.get().getEmail()).isEqualTo("hansolo@example.com");
    }

    @Test
    void shouldReturnEmptyWhenUserDoesNotExist() {

        Optional<User> result = userRepository
                .findByEmailIgnoreCase("unknown@example.com");

        assertThat(result).isEmpty();
    }

    @Test
    void shouldRejectDuplicateEmailIgnoringCase() {

        User firstUser = new User("John Doe", "john@example.com", "test-hash");

        User secondUser = new User("John Smith", "JOHN@example.com", "test-hash");

        userRepository.save(firstUser);

        assertThatThrownBy(() -> userRepository.saveAndFlush(secondUser))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

}
