package com.peackro.platform.deal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record MoveStageRequest(
        @Schema(description = "이동할 단계 index", example = "2") @NotNull @Min(0) @Max(4) Integer st) {}
