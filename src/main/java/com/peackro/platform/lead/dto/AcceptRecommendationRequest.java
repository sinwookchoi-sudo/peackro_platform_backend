package com.peackro.platform.lead.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 추천 리드를 파이프라인에 추가할 때의 입력. 회사·대표자·업종은 DART 정보로 채운다. */
public record AcceptRecommendationRequest(
        @Schema(description = "영업 담당", example = "김서연") @NotBlank @Size(max = 50) String ow,
        @Schema(description = "예상 금액 (백만원), 생략 시 50", example = "100") @Min(0) Long v,
        @Schema(description = "단계 index, 생략 시 0(리드)", example = "0") @Min(0) @Max(4) Integer st) {}
