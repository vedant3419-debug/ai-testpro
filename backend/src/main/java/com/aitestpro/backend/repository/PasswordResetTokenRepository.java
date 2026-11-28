package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    @Query("""
            select t from PasswordResetToken t
            join fetch t.user
            where t.tokenHash = :tokenHash
            """)
    Optional<PasswordResetToken> findByTokenHash(@Param("tokenHash") String tokenHash);
}
