package com.peackro.platform.deal.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 영업 딜(고객·리드).
 * <p>
 * ID 는 애플리케이션이 부여한다("d1", "d1734...")
 * 되돌리기로 이전 상태를 복원해도 같은 ID 가 유지되도록 하기 위함이다.
 */
@Entity
@Table(name = "deal")
public class Deal {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false, length = 100)
    private String company;

    @Column(nullable = false, length = 50)
    private String contactName;

    @Column(nullable = false, length = 50)
    private String contactTitle;

    @Column(nullable = false, length = 50)
    private String industry;

    /** 예상 금액 (백만원). */
    @Column(nullable = false)
    private long amount;

    /** 단계 index (0=리드 … 4=계약). */
    @Column(nullable = false)
    private int stage;

    @Column(nullable = false, length = 50)
    private String owner;

    @Column(nullable = false)
    private LocalDate lastContactDate;

    /** 딜 건강도 0~100. */
    @Column(nullable = false)
    private int health;

    @Column(nullable = false, length = 1000)
    private String memo;

    @OneToMany(mappedBy = "deal", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ActivityLog> logs = new ArrayList<>();

    @Version
    private Long version;

    protected Deal() {}

    public Deal(String id, String company, String contactName, String contactTitle, String industry, long amount,
                int stage, String owner, LocalDate lastContactDate, int health, String memo) {
        Stages.validate(stage);
        this.id = id;
        this.company = company;
        this.contactName = contactName;
        this.contactTitle = contactTitle == null ? "" : contactTitle;
        this.industry = industry;
        this.amount = amount;
        this.stage = stage;
        this.owner = owner;
        this.lastContactDate = lastContactDate;
        this.health = health;
        this.memo = memo == null ? "" : memo;
    }

    /** 단계 이동. 연락일을 오늘로 갱신하고, 계약 단계면 건강도를 최소 90으로 올린다. */
    public boolean moveTo(int newStage, LocalDate today) {
        Stages.validate(newStage);
        if (newStage == stage) return false;
        this.stage = newStage;
        this.lastContactDate = today;
        if (newStage == Stages.WON) this.health = Math.max(this.health, 90);
        addLog(today, "단계 변경: " + Stages.of(newStage).k());
        return true;
    }

    /** 통화·미팅 메모. 최근 메모와 연락일을 갱신한다. */
    public void addNote(String text, LocalDate today) {
        this.memo = text;
        this.lastContactDate = today;
        addLog(today, text);
    }

    /** 재연락 완료. 연락일만 오늘로 갱신하고 활동 기록을 남긴다 (최근 메모는 유지). */
    public void markContacted(LocalDate today) {
        this.lastContactDate = today;
        addLog(today, "재연락 완료");
    }

    public void addLog(LocalDate date, String text) {
        logs.add(new ActivityLog(this, date, text));
    }

    public long daysSinceLastContact(LocalDate today) {
        return Math.max(0, ChronoUnit.DAYS.between(lastContactDate, today));
    }

    public boolean isOpen() {
        return stage < Stages.WON;
    }

    public boolean isWon() {
        return stage == Stages.WON;
    }

    public boolean needsFollowUp(LocalDate today) {
        return isOpen() && daysSinceLastContact(today) >= Stages.FOLLOW_UP_DAYS;
    }

    public boolean isRisky(LocalDate today) {
        return isOpen() && (daysSinceLastContact(today) >= 14 || health < 45);
    }

    public String getId() { return id; }
    public String getCompany() { return company; }
    public String getContactName() { return contactName; }
    public String getContactTitle() { return contactTitle; }
    public String getIndustry() { return industry; }
    public long getAmount() { return amount; }
    public int getStage() { return stage; }
    public String getOwner() { return owner; }
    public LocalDate getLastContactDate() { return lastContactDate; }
    public int getHealth() { return health; }
    public String getMemo() { return memo; }
    public List<ActivityLog> getLogs() { return Collections.unmodifiableList(logs); }
}
