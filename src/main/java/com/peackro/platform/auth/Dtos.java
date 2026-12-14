package com.peackro.platform.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** 지갑 로그인 요청·응답. */
public final class Dtos {

    private Dtos() {}

    public record WalletConfig(
            @Schema(description = "로그인 필요 여부") boolean authRequired,
            @Schema(description = "체인 ID", example = "11155111") long chainId,
            @Schema(description = "체인 ID (16진수, 메타마스크 wallet_switchEthereumChain 용)", example = "0xaa36a7") String chainIdHex,
            @Schema(example = "Sepolia") String chainName,
            @Schema(description = "잔액을 표시할 토큰 이름", example = "SALT") String tokenSymbol,
            @Schema(description = "토큰(ERC-20) 컨트랙트 주소, 없으면 null") String tokenAddress) {}

    public record ChallengeRequest(
            @Schema(description = "지갑 주소", example = "0x5aAeb6053F3E94C9b9A09f33669435E7Ef1BeAed")
            @NotBlank @Pattern(regexp = "^0x[0-9a-fA-F]{40}$", message = "지갑 주소 형식이 아닙니다.") String address,
            @Schema(description = "로그인하는 화면의 origin (예: http://localhost:5173)", example = "http://localhost:5173")
            @NotBlank @Size(max = 200) String origin) {}

    public record ChallengeResponse(
            @Schema(description = "지갑으로 서명할 메시지 (EIP-4361)") String message,
            String nonce,
            Instant expiresAt) {}

    public record VerifyRequest(
            @NotBlank @Size(max = 1000) String message,
            @Schema(description = "personal_sign 서명 (0x + 130자리 16진수)")
            @NotBlank @Pattern(regexp = "^0x[0-9a-fA-F]{130}$", message = "서명 형식이 아닙니다.") String signature) {}

    public record SessionResponse(
            @Schema(description = "API 호출 시 Authorization: Bearer {token}") String token,
            @Schema(description = "지갑 주소 (EIP-55)") String address,
            long chainId,
            Instant expiresAt) {}

    public record Me(String address, long chainId, Instant expiresAt) {}
}
