package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.AuthSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AuthSessionRepository extends JpaRepository<AuthSession, Long> {

    @Query("""
            select s from AuthSession s
            join fetch s.user
            where s.token = :token and s.revokedAt is null
            """)
    Optional<AuthSession> findByTokenAndRevokedAtIsNull(@Param("token") String token);
}
