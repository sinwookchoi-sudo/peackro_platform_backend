package com.peackro.platform.auth;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AuthSessionRepository extends JpaRepository<AuthSession, String> {

    @Modifying
    @Query("delete from AuthSession s where s.expiresAt < ?1")
    void deleteExpired(Instant now);
}
