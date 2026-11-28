package com.aitestpro.backend.config;

/**
 * Password hashing is configured in {@link SecurityConfig#passwordEncoder()}.
 * This class is kept empty so older references do not break compilation if any remain.
 *
 * @deprecated Use {@link SecurityConfig} instead.
 */
@Deprecated
public final class PasswordEncoderConfig {

    private PasswordEncoderConfig() {
    }
}
