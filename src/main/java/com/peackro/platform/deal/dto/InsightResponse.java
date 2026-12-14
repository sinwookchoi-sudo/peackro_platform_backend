package com.peackro.platform.deal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record InsightResponse(
        @Schema(description = "인사이트 신호") List<Signal> signals,
        @Schema(description = "추천 다음 행동") String nextAction) {

    /** tone: "good" | "bad" | "" (프론트엔드 SignalTone) */
    public record Signal(@Schema(example = "bad") String tone, String text) {}
}
