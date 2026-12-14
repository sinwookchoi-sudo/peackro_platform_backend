package com.peackro.platform.deal.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 상단 KPI. 금액 단위는 모두 백만원. */
public record KpiResponse(
        @Schema(description = "진행 중 파이프라인 금액") long pipelineAmount,
        @Schema(description = "진행 중 딜 수") long openCount,
        @Schema(description = "가중 예상 매출 (단계별 확률 반영, 반올림)") long weightedAmount,
        @Schema(description = "계약 완료 금액") long wonAmount,
        @Schema(description = "계약 완료 딜 수") long wonCount,
        @Schema(description = "주의 필요 딜 수 (14일 무연락 또는 건강도 45점 미만)") long riskCount,
        @Schema(description = "재연락 필요 딜 수 (진행 중이면서 15일 이상 무연락). 헤더 배지용") long followUpCount) {}
