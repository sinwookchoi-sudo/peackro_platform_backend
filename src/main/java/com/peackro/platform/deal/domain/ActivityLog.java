package com.peackro.platform.deal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

/** 딜 활동 기록 (단계 변경, 통화·미팅 메모 등). */
@Entity
@Table(name = "activity_log")
public class ActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deal_id")
    private Deal deal;

    @Column(name = "log_date", nullable = false)
    private LocalDate date;

    @Column(nullable = false, length = 1000)
    private String text;

    protected ActivityLog() {}

    ActivityLog(Deal deal, LocalDate date, String text) {
        this.deal = deal;
        this.date = date;
        this.text = text;
    }

    public Long getId() { return id; }
    public Deal getDeal() { return deal; }
    public LocalDate getDate() { return date; }
    public String getText() { return text; }
}
