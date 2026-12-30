package com.peackro.platform.trading;

import io.swagger.v3.oas.annotations.media.Schema;

/** 거래량 급증 기록(trading_volume_up)에 여러 번 등장한 회사. 날짜는 DB에 저장된 값 그대로(yyyy-MM-dd). */
@Schema(description = "거래가 활발한 기업")
public record ActiveCompany(
        @Schema(description = "종목코드", example = "005930") String stockCode,
        @Schema(description = "회사명", example = "삼성전자") String corpName,
        @Schema(description = "거래량 급증 기록 횟수", example = "3") long appearCount,
        @Schema(description = "처음 등장한 날", example = "2026-12-01") String firstDate,
        @Schema(description = "가장 최근 등장한 날", example = "2026-12-20") String lastDate) {}
