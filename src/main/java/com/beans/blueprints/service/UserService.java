package com.beans.blueprints.service;

import com.beans.blueprints.dto.ProfileUpdateRequest;
import com.beans.blueprints.dto.PublicUserResponse;
import com.beans.blueprints.dto.UserCreateRequest;
import com.beans.blueprints.dto.UserResponse;
import com.beans.blueprints.entity.User;
import com.beans.blueprints.exception.BadRequestException;
import com.beans.blueprints.exception.ConflictException;
import com.beans.blueprints.exception.ResourceNotFoundException;
import com.beans.blueprints.repository.UserRepository;
import com.beans.blueprints.logging.LogSafe;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // Constructor injection: dependencies are final, the object is never half-built, easy to unit test.
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(UserCreateRequest request) {
        String username = request.username().trim();
        String email = request.email().trim();

        if (userRepository.existsByUsername(username)) {
            log.warn("Rejected: username '{}' is already taken", LogSafe.clean(username));
            throw new ConflictException("error.conflict.username", username);
        }
        if (userRepository.findByEmail(email).isPresent()) {
            log.warn("Rejected: an email address is already registered");
            throw new ConflictException("error.conflict.email", email);
        }

        User user = new User(username, email, encode(request.password()));
        User saved = userRepository.save(user);
        log.info("User registered: id={} username='{}'", saved.getId(), LogSafe.clean(username));
        return UserResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PublicUserResponse get(Long id) {
        return PublicUserResponse.from(getEntity(id));
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long id) {
        return UserResponse.from(getEntity(id));
    }

    @Transactional
    public UserResponse updateProfile(Long id, ProfileUpdateRequest request) {
        User user = getEntity(id);
        String username = request.username().trim();
        String email = request.email().trim();

        if (!username.equals(user.getUsername()) && userRepository.existsByUsername(username)) {
            log.warn("Rejected: username '{}' is already taken", LogSafe.clean(username));
            throw new ConflictException("error.conflict.username", username);
        }
        if (userRepository.findByEmail(email).filter(other -> !other.getId().equals(id)).isPresent()) {
            log.warn("Rejected: an email address is already registered");
            throw new ConflictException("error.conflict.email", email);
        }

        user.setUsername(username);
        user.setEmail(email);
        if (request.password() != null) {
            user.setPassword(encode(request.password()));
        }
        log.info("Profile updated: userId={} passwordChanged={}", id, request.password() != null);
        return UserResponse.from(user);
    }

    /** BCrypt's limit is 72 BYTES; non-ASCII characters take more than one. */
    private String encode(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("error.password.tooLong");
        }
        return passwordEncoder.encode(password);
    }

    /** Internal helper for other services (they need the entity, not the DTO). */
    @Transactional(readOnly = true)
    public User getEntity(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
