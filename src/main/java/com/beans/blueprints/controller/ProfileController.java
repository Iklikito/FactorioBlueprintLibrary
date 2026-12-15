package com.beans.blueprints.controller;

import com.beans.blueprints.dto.ProfileUpdateRequest;
import com.beans.blueprints.dto.UserResponse;
import com.beans.blueprints.security.AppUserDetails;
import com.beans.blueprints.service.AccountService;
import com.beans.blueprints.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The caller's own account. No id in the URL, so nobody can address someone else's. */
@RestController
@RequestMapping("/api/profile")
@SecurityRequirement(name = "basicAuth")
public class ProfileController {

    private final UserService userService;
    private final AccountService accountService;

    public ProfileController(UserService userService, AccountService accountService) {
        this.userService = userService;
        this.accountService = accountService;
    }

    @Operation(summary = "Get your profile")
    @GetMapping
    public UserResponse get(@AuthenticationPrincipal AppUserDetails caller) {
        return userService.getProfile(caller.getId());
    }

    @Operation(summary = "Update your profile", description = "After changing username or password, use the new ones.")
    @PutMapping
    public UserResponse update(@AuthenticationPrincipal AppUserDetails caller,
                               @Valid @RequestBody ProfileUpdateRequest request) {
        return userService.updateProfile(caller.getId(), request);
    }

    @Operation(summary = "Delete your account and all of your content")
    @DeleteMapping
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AppUserDetails caller) {
        accountService.delete(caller.getId());
        return ResponseEntity.noContent().build();
    }
}
