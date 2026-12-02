package com.aitestpro.backend.controller;

import com.aitestpro.backend.domain.enums.UserRole;
import com.aitestpro.backend.dto.user.CreateUserRequest;
import com.aitestpro.backend.dto.user.UpdateUserRequest;
import com.aitestpro.backend.dto.user.UserResponse;
import com.aitestpro.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(request));
    }

    @GetMapping
    public List<UserResponse> list() {
        return userService.listAll();
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable Long id) {
        return userService.getById(id);
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return userService.update(id, request);
    }

    @DeleteMapping("/logged-in")
    public Map<String, Integer> deleteLoggedIn() {
        return Map.of("deleted", userService.deleteLoggedInUsers());
    }

    @DeleteMapping("/by-role/{role}")
    public Map<String, Integer> deleteByRole(@PathVariable String role) {
        UserRole parsed;
        try {
            parsed = UserRole.valueOf(role.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new com.aitestpro.backend.common.BusinessException("Unknown role: " + role);
        }
        return Map.of("deleted", userService.deleteByRole(parsed));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
