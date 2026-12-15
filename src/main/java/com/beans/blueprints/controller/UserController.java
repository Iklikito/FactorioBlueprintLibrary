package com.beans.blueprints.controller;

import com.beans.blueprints.dto.PublicUserResponse;
import com.beans.blueprints.dto.UserCreateRequest;
import com.beans.blueprints.dto.UserResponse;
import com.beans.blueprints.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Controllers are thin: HTTP in, call one service method, HTTP out. No business logic, no repositories. */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "Register a new account")
    @PostMapping
    public ResponseEntity<UserResponse> register(@Valid @RequestBody UserCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.register(request));
    }

    @Operation(summary = "Get public user info")
    @GetMapping("/{id}")
    public PublicUserResponse get(@PathVariable("id") Long id) {
        return userService.get(id);
    }
}
