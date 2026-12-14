package com.peackro.platform.lead.dart;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * OpenDART(금융감독원 전자공시) 연동 설정.
 *
 * @param apiKey        OpenDART 인증키 (https://opendart.fss.or.kr 에서 발급, 환경변수 DART_API_KEY)
 * @param baseUrl       OpenDART API 주소
 * @param dailyCount    하루 추천 리드 수
 * @param lookbackDays  추천 후보로 볼 최근 공시 기간(일)
 * @param prefetchCron  추천 리드를 미리 만들어 둘 시각 (비우면 첫 조회 때 생성)
 */
@ConfigurationProperties(prefix = "app.dart")
public record DartProperties(String apiKey, String baseUrl, int dailyCount, int lookbackDays, String prefetchCron) {

    public DartProperties {
        if (baseUrl == null || baseUrl.isBlank()) baseUrl = "https://opendart.fss.or.kr/api";
        if (dailyCount <= 0) dailyCount = 5;
        if (lookbackDays <= 0) lookbackDays = 7;
    }

    public boolean configured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
