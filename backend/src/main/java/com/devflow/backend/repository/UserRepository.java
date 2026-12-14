package com.devflow.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.devflow.backend.entity.User;

import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

}
