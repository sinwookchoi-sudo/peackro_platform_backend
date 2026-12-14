package com.peackro.platform.auth;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AuthChallengeRepository extends JpaRepository<AuthChallenge, String> {

    @Modifying
    @Query("delete from AuthChallenge c where c.expiresAt < ?1 or c.used = true")
    void deleteStale(Instant now);
}
