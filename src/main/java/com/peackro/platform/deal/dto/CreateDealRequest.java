package com.peackro.platform.deal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 리드 추가 요청. 프론트엔드 {@code NewDeal} 과 동일한 형태. */
public record CreateDealRequest(
        @Schema(description = "회사", example = "새벽상사") @NotBlank @Size(max = 100) String co,
        @Schema(description = "담당자", example = "김하나") @NotBlank @Size(max = 50) String ct,
        @Schema(description = "직책", example = "구매 팀장") @Size(max = 50) String ti,
        @Schema(description = "업종 (비우면 '기타')", example = "유통") @Size(max = 50) String ind,
        @Schema(description = "예상 금액 (백만원)", example = "50") @NotNull @Min(0) Long v,
        @Schema(description = "단계 index", example = "0") @NotNull @Min(0) @Max(4) Integer st,
        @Schema(description = "영업 담당", example = "김서연") @NotBlank @Size(max = 50) String ow) {}
