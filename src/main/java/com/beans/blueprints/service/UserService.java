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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
public class UserService {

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
            throw new ConflictException("Username '" + username + "' is already taken");
        }
        if (userRepository.findByEmail(email).isPresent()) {
            throw new ConflictException("Email '" + email + "' is already registered");
        }

        User user = new User(username, email, encode(request.password()));
        return UserResponse.from(userRepository.save(user));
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
            throw new ConflictException("Username '" + username + "' is already taken");
        }
        if (userRepository.findByEmail(email).filter(other -> !other.getId().equals(id)).isPresent()) {
            throw new ConflictException("Email '" + email + "' is already registered");
        }

        user.setUsername(username);
        user.setEmail(email);
        if (request.password() != null) {
            user.setPassword(encode(request.password()));
        }
        return UserResponse.from(user);
    }

    /** BCrypt's limit is 72 BYTES; non-ASCII characters take more than one. */
    private String encode(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("Password is too long (72 bytes maximum)");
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
