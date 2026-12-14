package com.peackro.platform.auth;

import java.net.URI;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** EIP-4361 (Sign-In with Ethereum) 메시지. */
final class SiweMessage {

    static final String STATEMENT = "Peackro Insight에 메타마스크 지갑으로 로그인합니다.";
    private static final Pattern NONCE = Pattern.compile("^Nonce: ([0-9A-Za-z]{8,32})$", Pattern.MULTILINE);

    private SiweMessage() {}

    static String build(String origin, String checksumAddress, long chainId, String nonce, Instant issuedAt,
                        Instant expiresAt) {
        URI uri = URI.create(origin);
        String domain = uri.getPort() > 0 ? uri.getHost() + ":" + uri.getPort() : uri.getHost();
        return domain + " wants you to sign in with your Ethereum account:\n"
                + checksumAddress + "\n\n"
                + STATEMENT + "\n\n"
                + "URI: " + origin + "\n"
                + "Version: 1\n"
                + "Chain ID: " + chainId + "\n"
                + "Nonce: " + nonce + "\n"
                + "Issued At: " + issuedAt + "\n"
                + "Expiration Time: " + expiresAt;
    }

    static Optional<String> nonceOf(String message) {
        Matcher m = NONCE.matcher(message);
        return m.find() ? Optional.of(m.group(1)) : Optional.empty();
    }
}
