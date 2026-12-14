package com.peackro.platform.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 로그인 세션. 토큰 원문은 저장하지 않고 SHA-256 해시만 저장한다. */
@Entity
@Table(name = "auth_session")
public class AuthSession {

    @Id
    @Column(length = 64)
    private String tokenHash;

    @Column(nullable = false, length = 42)
    private String address;

    @Column(nullable = false)
    private long chainId;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;

    protected AuthSession() {}

    public AuthSession(String tokenHash, String address, long chainId, Instant createdAt, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.address = address;
        this.chainId = chainId;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public String getTokenHash() { return tokenHash; }
    public String getAddress() { return address; }
    public long getChainId() { return chainId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
}
