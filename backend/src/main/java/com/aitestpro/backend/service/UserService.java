package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.UserRole;
import com.aitestpro.backend.dto.user.CreateUserRequest;
import com.aitestpro.backend.dto.user.UpdateUserRequest;
import com.aitestpro.backend.dto.user.UserResponse;
import com.aitestpro.backend.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse create(CreateUserRequest request) {
        if (userRepository.existsByUsernameIgnoreCase(request.getUsername())) {
            throw new BusinessException("Username already exists: " + request.getUsername());
        }
        if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new BusinessException("Email already exists: " + request.getEmail());
        }

        String hash = passwordEncoder.encode(request.getPassword());
        User user = new User(
                request.getUsername().trim(),
                request.getEmail().trim().toLowerCase(),
                hash,
                request.getFullName().trim(),
                request.getRole()
        );
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return UserResponse.from(findUser(id));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listAll() {
        return userRepository.findAll()
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<User> listActiveByRole(UserRole role) {
        return userRepository.findByRoleAndActiveTrue(role);
    }

    public UserResponse update(Long id, UpdateUserRequest request) {
        User user = findUser(id);

        boolean emailTaken = userRepository.existsByEmailIgnoreCase(request.getEmail())
                && !user.getEmail().equalsIgnoreCase(request.getEmail());
        if (emailTaken) {
            throw new BusinessException("Email already exists: " + request.getEmail());
        }

        user.setEmail(request.getEmail().trim().toLowerCase());
        user.setFullName(request.getFullName().trim());
        user.setRole(request.getRole());
        user.setActive(request.getActive());
        return UserResponse.from(user);
    }

    public void delete(Long id) {
        User user = findUser(id);
        userRepository.delete(user);
    }

    public User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }
}
