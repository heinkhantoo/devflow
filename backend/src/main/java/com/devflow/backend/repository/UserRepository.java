package com.devflow.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.devflow.backend.entity.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    Boolean existsByEmail(String email);

}
