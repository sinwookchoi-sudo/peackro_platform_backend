package com.peackro.platform.lead.dto;

import com.peackro.platform.lead.domain.LeadRecommendation;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(description = "DART 공시 기반 추천 리드")
public record RecommendationResponse(
        Long id,
        @Schema(description = "추천일") LocalDate date,
        @Schema(description = "DART 고유번호", example = "00126380") String corpCode,
        @Schema(description = "회사명", example = "삼성전자") String corpName,
        @Schema(description = "종목코드", example = "005930") String stockCode,
        @Schema(description = "시장 (유가증권, 코스닥, 코넥스, 기타)", example = "유가증권") String market,
        @Schema(description = "대표자") String ceo,
        @Schema(description = "업종 (딜 화면 업종 이름)", example = "제조") String industry,
        @Schema(description = "KSIC 업종 코드") String industryCode,
        String address,
        @Schema(description = "홈페이지 (http(s):// 포함)") String homepage,
        String phone,
        @Schema(description = "추천 근거 공시 제목") String reportName,
        @Schema(description = "공시일") LocalDate reportDate,
        @Schema(description = "추천 이유") String reason,
        @Schema(description = "DART 공시 원문 링크") String dartUrl,
        @Schema(description = "NEW | ADDED | DISMISSED") String status,
        @Schema(description = "리드로 추가된 경우 딜 ID") String dealId) {

    public static RecommendationResponse from(LeadRecommendation r) {
        return new RecommendationResponse(r.getId(), r.getRecommendDate(), r.getCorpCode(), r.getCorpName(),
                r.getStockCode(), market(r.getCorpCls()), r.getCeo(), r.getIndustry(), r.getIndustryCode(),
                r.getAddress(), r.getHomepage(), r.getPhone(), r.getReportName(), r.getReportDate(), r.getReason(),
                "https://dart.fss.or.kr/dsaf001/main.do?rcpNo=" + r.getReceiptNo(), r.getStatus().name(),
                r.getDealId());
    }

    private static String market(String cls) {
        if (cls == null) return "기타";
        return switch (cls) {
            case "Y" -> "유가증권";
            case "K" -> "코스닥";
            case "N" -> "코넥스";
            default -> "기타";
        };
    }
}
