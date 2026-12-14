package com.peackro.platform.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 메타마스크 지갑 로그인(Sign-In with Ethereum) 설정.
 *
 * @param authRequired      true 면 /api/** 호출에 로그인이 필요하다 (/api/auth/** 제외)
 * @param chainId           로그인에 쓰는 네트워크 (기본 Sepolia 테스트넷 11155111)
 * @param chainName         네트워크 이름 (화면 표시용)
 * @param tokenSymbol       화면에 잔액을 보여줄 토큰 이름
 * @param tokenAddress      토큰(ERC-20) 컨트랙트 주소. 비우면 잔액을 표시하지 않는다
 * @param sessionHours      로그인 유지 시간
 * @param challengeMinutes  서명 요청 메시지 유효 시간
 */
@ConfigurationProperties(prefix = "app.wallet")
public record WalletProperties(Boolean authRequired, Long chainId, String chainName, String tokenSymbol,
                               String tokenAddress, Integer sessionHours, Integer challengeMinutes) {

    public WalletProperties {
        if (authRequired == null) authRequired = true;
        if (chainId == null) chainId = 11155111L;
        if (chainName == null || chainName.isBlank()) chainName = "Sepolia";
        if (tokenSymbol == null || tokenSymbol.isBlank()) tokenSymbol = "SALT";
        if (tokenAddress != null && tokenAddress.isBlank()) tokenAddress = null;
        if (sessionHours == null || sessionHours <= 0) sessionHours = 24 * 7;
        if (challengeMinutes == null || challengeMinutes <= 0) challengeMinutes = 10;
    }
}
