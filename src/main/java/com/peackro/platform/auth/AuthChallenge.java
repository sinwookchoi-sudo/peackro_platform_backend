package com.peackro.platform.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 지갑에 서명을 요청한 로그인 메시지. 한 번만 쓸 수 있다. */
@Entity
@Table(name = "auth_challenge")
public class AuthChallenge {

    @Id
    @Column(length = 32)
    private String nonce;

    @Column(nullable = false, length = 42)
    private String address;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean used;

    protected AuthChallenge() {}

    public AuthChallenge(String nonce, String address, String message, Instant expiresAt) {
        this.nonce = nonce;
        this.address = address;
        this.message = message;
        this.expiresAt = expiresAt;
    }

    public void markUsed() {
        this.used = true;
    }

    public String getNonce() { return nonce; }
    public String getAddress() { return address; }
    public String getMessage() { return message; }
    public Instant getExpiresAt() { return expiresAt; }
    public boolean isUsed() { return used; }
}
