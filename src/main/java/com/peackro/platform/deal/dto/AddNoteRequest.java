package com.peackro.platform.deal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddNoteRequest(
        @Schema(description = "통화·미팅 메모", example = "다음 주 화요일 데모 확정") @NotBlank @Size(max = 1000) String t) {}
