package com.peackro.platform.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peackro.platform.common.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** app.wallet.auth-required=true 이면 /api/** (로그인 API 제외) 호출에 지갑 로그인 토큰을 요구한다. */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String ADDRESS_ATTR = "walletAddress";

    private final WalletAuthService auth;
    private final WalletProperties wallet;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(WalletAuthService auth, WalletProperties wallet, ObjectMapper objectMapper) {
        this.auth = auth;
        this.wallet = wallet;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        if (HttpMethod.OPTIONS.matches(req.getMethod())) return true;
        var me = auth.session(bearer(req));
        me.ifPresent(m -> req.setAttribute(ADDRESS_ATTR, m.address()));
        if (me.isPresent() || !wallet.authRequired()) return true;

        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(res.getWriter(), ErrorResponse.of(401, "Unauthorized", "메타마스크 지갑으로 로그인하세요."));
        return false;
    }

    static String bearer(HttpServletRequest req) {
        String h = req.getHeader("Authorization");
        return h != null && h.startsWith("Bearer ") ? h.substring(7).trim() : null;
    }
}
