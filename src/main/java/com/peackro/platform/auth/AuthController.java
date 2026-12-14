package com.peackro.platform.auth;

import com.peackro.platform.auth.Dtos.ChallengeRequest;
import com.peackro.platform.auth.Dtos.ChallengeResponse;
import com.peackro.platform.auth.Dtos.Me;
import com.peackro.platform.auth.Dtos.SessionResponse;
import com.peackro.platform.auth.Dtos.VerifyRequest;
import com.peackro.platform.auth.Dtos.WalletConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Wallet auth", description = "메타마스크 지갑 로그인 (Sign-In with Ethereum, Sepolia)")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final WalletAuthService auth;
    private final WalletProperties wallet;

    public AuthController(WalletAuthService auth, WalletProperties wallet) {
        this.auth = auth;
        this.wallet = wallet;
    }

    @Operation(summary = "지갑 설정", description = "로그인 필요 여부, 네트워크(Sepolia), 토큰(SALT) 정보")
    @GetMapping("/config")
    public WalletConfig config() {
        return new WalletConfig(wallet.authRequired(), wallet.chainId(), "0x" + Long.toHexString(wallet.chainId()),
                wallet.chainName(), wallet.tokenSymbol(), wallet.tokenAddress());
    }

    @Operation(summary = "로그인 메시지 요청", description = "지갑으로 서명할 EIP-4361 메시지를 만든다. 10분 동안 한 번만 쓸 수 있다.")
    @PostMapping("/challenge")
    public ChallengeResponse challenge(@Valid @RequestBody ChallengeRequest req) {
        return auth.challenge(req.address(), req.origin());
    }

    @Operation(summary = "서명 확인 후 로그인", description = "성공하면 세션 토큰을 준다. 이후 API 호출에 Authorization: Bearer {token}.")
    @PostMapping("/verify")
    public SessionResponse verify(@Valid @RequestBody VerifyRequest req) {
        return auth.verify(req.message(), req.signature());
    }

    @Operation(summary = "로그인한 지갑")
    @GetMapping("/me")
    public Me me(HttpServletRequest req) {
        return auth.session(AuthInterceptor.bearer(req))
                .orElseThrow(() -> new UnauthorizedException("메타마스크 지갑으로 로그인하세요."));
    }

    @Operation(summary = "로그아웃")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest req) {
        auth.logout(AuthInterceptor.bearer(req));
        return ResponseEntity.noContent().build();
    }
}
