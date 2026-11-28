package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository Pattern: Spring Data generates the implementation at runtime.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhoneE164(String phoneE164);

    Optional<User> findByUsernameIgnoreCase(String username);

    List<User> findAllByEmailIgnoreCase(String email);

    Optional<User> findFirstByEmailIgnoreCaseOrderByIdAsc(String email);

    Optional<User> findByPhoneE164(String phoneE164);

    List<User> findByRoleAndActiveTrue(UserRole role);
}
