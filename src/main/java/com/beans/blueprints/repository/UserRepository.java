package com.beans.blueprints.repository;

import com.beans.blueprints.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Method-name query #1: Spring Data derives "SELECT COUNT(*) > 0 ... WHERE username = ?"
    boolean existsByUsername(String username);

    Optional<User> findByUsername(String username);

    // Method-name query #2
    Optional<User> findByEmail(String email);
}
