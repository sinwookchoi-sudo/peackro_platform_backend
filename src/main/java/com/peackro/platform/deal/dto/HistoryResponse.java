package com.peackro.platform.deal.dto;

import java.time.Instant;
import java.util.List;

public record HistoryResponse(boolean canUndo, List<Entry> entries) {

    public record Entry(Long id, String label, Instant createdAt) {}
}
