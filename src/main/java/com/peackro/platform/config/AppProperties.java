package com.peackro.platform.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 애플리케이션 설정.
 *
 * @param timezone       "N일 전 연락" 계산과 활동 기록 날짜에 쓰는 시간대
 * @param corsOrigins    프론트엔드(Vite) 개발 서버 등 허용할 Origin 목록
 * @param seedOnStartup  DB가 비어 있으면 샘플 딜을 채울지 여부
 * @param historyLimit   되돌리기 기록 최대 보관 개수
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(String timezone, List<String> corsOrigins, boolean seedOnStartup, int historyLimit) {

    public AppProperties {
        if (timezone == null || timezone.isBlank()) timezone = "Asia/Seoul";
        if (corsOrigins == null) corsOrigins = List.of("http://localhost:5173");
        if (historyLimit <= 0) historyLimit = 30;
    }
}
