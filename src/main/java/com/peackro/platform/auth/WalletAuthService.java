package com.peackro.platform.auth;

import com.peackro.platform.config.AppProperties;
import com.peackro.platform.auth.Dtos.ChallengeResponse;
import com.peackro.platform.auth.Dtos.Me;
import com.peackro.platform.auth.Dtos.SessionResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.web3j.crypto.Keys;

/**
 * 메타마스크 지갑 로그인 (Sign-In with Ethereum).
 * <ol>
 *   <li>challenge: 서버가 nonce 를 넣은 EIP-4361 메시지를 만들어 저장하고 돌려준다.</li>
 *   <li>지갑이 그 메시지에 personal_sign 으로 서명한다.</li>
 *   <li>verify: 저장한 메시지와 같은지, 만료·재사용이 아닌지 확인하고, 서명에서 복원한 주소가 요청한 주소와 같으면
 *       세션 토큰을 발급한다.</li>
 * </ol>
 */
@Service
@Transactional
public class WalletAuthService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALPHANUM = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private final AuthChallengeRepository challenges;
    private final AuthSessionRepository sessions;
    private final WalletProperties wallet;
    private final AppProperties app;
    private final Clock clock;

    public WalletAuthService(AuthChallengeRepository challenges, AuthSessionRepository sessions,
                             WalletProperties wallet, AppProperties app, Clock clock) {
        this.challenges = challenges;
        this.sessions = sessions;
        this.wallet = wallet;
        this.app = app;
        this.clock = clock;
    }

    public ChallengeResponse challenge(String address, String origin) {
        String normalizedOrigin = origin.replaceAll("/+$", "");
        if (!app.corsOrigins().contains(normalizedOrigin)) {
            throw new IllegalArgumentException("허용되지 않은 화면 주소입니다: " + normalizedOrigin
                    + " (app.cors-origins 에 추가하세요)");
        }
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        challenges.deleteStale(now);
        String nonce = randomNonce(16);
        Instant expiresAt = now.plus(Duration.ofMinutes(wallet.challengeMinutes()));
        String checksum = Keys.toChecksumAddress(address);
        String message = SiweMessage.build(normalizedOrigin, checksum, wallet.chainId(), nonce, now, expiresAt);
        challenges.save(new AuthChallenge(nonce, checksum.toLowerCase(), message, expiresAt));
        return new ChallengeResponse(message, nonce, expiresAt);
    }

    public SessionResponse verify(String message, String signature) {
        String nonce = SiweMessage.nonceOf(message)
                .orElseThrow(() -> new UnauthorizedException("로그인 메시지 형식이 올바르지 않습니다."));
        AuthChallenge c = challenges.findById(nonce)
                .orElseThrow(() -> new UnauthorizedException("로그인 요청을 찾을 수 없습니다. 다시 시도하세요."));
        Instant now = clock.instant();
        if (c.isUsed()) throw new UnauthorizedException("이미 사용한 로그인 요청입니다. 다시 시도하세요.");
        if (now.isAfter(c.getExpiresAt())) throw new UnauthorizedException("로그인 요청이 만료되었습니다. 다시 시도하세요.");
        if (!c.getMessage().equals(message)) throw new UnauthorizedException("서명한 메시지가 요청과 다릅니다.");

        String signer = SignatureVerifier.recoverAddress(message, signature)
                .orElseThrow(() -> new UnauthorizedException("서명을 확인할 수 없습니다."));
        if (!signer.equals(c.getAddress())) throw new UnauthorizedException("서명한 지갑이 요청한 지갑과 다릅니다.");
        c.markUsed();

        sessions.deleteExpired(now);
        String token = randomToken();
        Instant expiresAt = now.plus(Duration.ofHours(wallet.sessionHours()));
        sessions.save(new AuthSession(sha256(token), c.getAddress(), wallet.chainId(), now, expiresAt));
        return new SessionResponse(token, Keys.toChecksumAddress(c.getAddress()), wallet.chainId(), expiresAt);
    }

    @Transactional(readOnly = true)
    public Optional<Me> session(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        return sessions.findById(sha256(token))
                .filter(s -> clock.instant().isBefore(s.getExpiresAt()))
                .map(s -> new Me(Keys.toChecksumAddress(s.getAddress()), s.getChainId(), s.getExpiresAt()));
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) sessions.deleteById(sha256(token));
    }

    private static String randomNonce(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) sb.append(ALPHANUM.charAt(RANDOM.nextInt(ALPHANUM.length())));
        return sb.toString();
    }

    private static String randomToken() {
        byte[] b = new byte[32];
        RANDOM.nextBytes(b);
        return HexFormat.of().formatHex(b);
    }

    static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
