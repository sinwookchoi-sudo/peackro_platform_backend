package com.peackro.platform.deal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 되돌리기용 스냅샷. 변경 직전의 전체 딜 목록을 JSON 으로 보관한다. */
@Entity
@Table(name = "history_entry")
public class HistoryEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String label;

    @Column(nullable = false, columnDefinition = "text")
    private String snapshot;

    @Column(nullable = false)
    private Instant createdAt;

    protected HistoryEntry() {}

    public HistoryEntry(String label, String snapshot, Instant createdAt) {
        this.label = label;
        this.snapshot = snapshot;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getLabel() { return label; }
    public String getSnapshot() { return snapshot; }
    public Instant getCreatedAt() { return createdAt; }
}
