package com.peackro.platform.lead.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

public record TodayRecommendationsResponse(
        @Schema(description = "추천일") LocalDate date,
        @Schema(description = "DART 인증키 설정 여부. false 면 items 는 비어 있고 message 에 안내가 들어 있다.") boolean configured,
        @Schema(description = "안내 메시지") String message,
        @Schema(description = "오늘의 추천 리드 (하루 동안 같은 목록)") List<RecommendationResponse> items) {}
