package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.UserRole;
import com.aitestpro.backend.dto.user.CreateUserRequest;
import com.aitestpro.backend.dto.user.UpdateUserRequest;
import com.aitestpro.backend.dto.user.UserResponse;
import com.aitestpro.backend.repository.UserRepository;
import com.aitestpro.backend.security.AuthSupport;
import com.aitestpro.backend.security.UserPrincipal;
import jakarta.persistence.EntityManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager entityManager;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, EntityManager entityManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.entityManager = entityManager;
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
        UserPrincipal principal = AuthSupport.currentPrincipalOrNull();
        boolean admin = principal != null && principal.getRole() == UserRole.ADMIN;
        Set<Long> online = admin ? onlineUserIds() : Set.of();
        return userRepository.findAll()
                .stream()
                .map(user -> UserResponse.from(user, admin && online.contains(user.getId())))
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

    /**
     * Administrator only. The user row is removed, so the username, email, and phone
     * can never sign in again and can be registered as a new account.
     * Projects and bugs stay; required owner columns move to the acting administrator.
     */
    public void delete(Long id) {
        UserPrincipal admin = requireAdmin();
        if (admin.getId().equals(id)) {
            throw new BusinessException("You cannot delete your own administrator account while you are signed in.");
        }
        User user = findUser(id);
        if (user.getRole() == UserRole.ADMIN) {
            throw new BusinessException("An administrator account cannot be deleted from User Logins.");
        }
        detachUserReferences(id, admin.getId());
        entityManager.createNativeQuery("DELETE FROM users WHERE id = ?1")
                .setParameter(1, id)
                .executeUpdate();
        entityManager.flush();
        entityManager.clear();
    }

    /**
     * Permanently deletes every Tester or every Developer account.
     */
    public int deleteByRole(UserRole role) {
        if (role != UserRole.QA_TESTER && role != UserRole.DEVELOPER) {
            throw new BusinessException("Only Tester and Developer accounts can be deleted this way.");
        }
        requireAdmin();
        List<Long> ids = userRepository.findAll().stream()
                .filter(user -> user.getRole() == role)
                .map(User::getId)
                .toList();
        for (Long id : ids) {
            delete(id);
        }
        return ids.size();
    }

    /**
     * Deletes every user who currently has an active login, except the signed-in administrator.
     */
    public int deleteLoggedInUsers() {
        UserPrincipal admin = requireAdmin();
        List<Long> ids = onlineUserIds().stream()
                .filter(id -> !id.equals(admin.getId()))
                .toList();
        int deleted = 0;
        for (Long id : ids) {
            User user = userRepository.findById(id).orElse(null);
            if (user == null || user.getRole() == UserRole.ADMIN) {
                continue;
            }
            delete(id);
            deleted++;
        }
        return deleted;
    }

    private UserPrincipal requireAdmin() {
        UserPrincipal principal = AuthSupport.requirePrincipal();
        if (principal.getRole() != UserRole.ADMIN) {
            throw new BusinessException("Only an Administrator can delete user logins.");
        }
        return principal;
    }

    private Set<Long> onlineUserIds() {
        List<Long> ids = entityManager.createQuery(
                        """
                        select distinct s.user.id from AuthSession s
                        where s.revokedAt is null and s.expiresAt > :now
                        """,
                        Long.class)
                .setParameter("now", Instant.now())
                .getResultList();
        return new HashSet<>(ids);
    }

    @SuppressWarnings("unchecked")
    private void detachUserReferences(long userId, long adminId) {
        List<Object[]> rows = entityManager.createNativeQuery(
                """
                SELECT k.TABLE_NAME, k.COLUMN_NAME, c.IS_NULLABLE, r.DELETE_RULE
                FROM information_schema.KEY_COLUMN_USAGE k
                JOIN information_schema.COLUMNS c
                  ON c.TABLE_SCHEMA = k.TABLE_SCHEMA
                 AND c.TABLE_NAME = k.TABLE_NAME
                 AND c.COLUMN_NAME = k.COLUMN_NAME
                JOIN information_schema.REFERENTIAL_CONSTRAINTS r
                  ON r.CONSTRAINT_SCHEMA = k.TABLE_SCHEMA
                 AND r.TABLE_NAME = k.TABLE_NAME
                 AND r.CONSTRAINT_NAME = k.CONSTRAINT_NAME
                WHERE k.REFERENCED_TABLE_SCHEMA = DATABASE()
                  AND k.REFERENCED_TABLE_NAME = 'users'
                  AND k.TABLE_NAME <> 'users'
                """
        ).getResultList();

        for (Object[] row : rows) {
            String table = String.valueOf(row[0]);
            String column = String.valueOf(row[1]);
            String nullable = String.valueOf(row[2]);
            String deleteRule = String.valueOf(row[3]);
            if (!table.matches("[A-Za-z0-9_]+") || !column.matches("[A-Za-z0-9_]+")) {
                continue;
            }
            if ("CASCADE".equalsIgnoreCase(deleteRule) || "SET NULL".equalsIgnoreCase(deleteRule)) {
                continue;
            }
            if ("YES".equalsIgnoreCase(nullable)) {
                entityManager.createNativeQuery(
                        "UPDATE `" + table + "` SET `" + column + "` = NULL WHERE `" + column + "` = ?1"
                ).setParameter(1, userId).executeUpdate();
            } else if (isRemovableLink(table)) {
                entityManager.createNativeQuery(
                        "DELETE FROM `" + table + "` WHERE `" + column + "` = ?1"
                ).setParameter(1, userId).executeUpdate();
            } else {
                entityManager.createNativeQuery(
                        "UPDATE `" + table + "` SET `" + column + "` = ?1 WHERE `" + column + "` = ?2"
                ).setParameter(1, adminId).setParameter(2, userId).executeUpdate();
            }
        }
        entityManager.flush();
    }

    private static boolean isRemovableLink(String table) {
        return "otp_challenges".equals(table)
                || "auth_sessions".equals(table)
                || "password_reset_tokens".equals(table)
                || "user_preferences".equals(table)
                || table.contains("_cc")
                || table.endsWith("_users");
    }

    public User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }
}
