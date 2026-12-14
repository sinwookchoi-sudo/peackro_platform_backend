package com.peackro.platform.deal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 재연락 필요 화면 (프론트엔드 FollowUpView). */
public record FollowUpResponse(
        @Schema(description = "기준 일수", example = "15") int thresholdDays,
        @Schema(description = "건수 (헤더 배지)", example = "4") int count,
        @Schema(description = "딜 목록, 무연락 기간이 긴 순") List<DealResponse> deals) {}
