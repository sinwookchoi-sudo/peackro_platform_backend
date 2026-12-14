package com.peackro.platform.lead.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;

/** DART 공시 기반 추천 리드. 날짜별로 정해진 개수만큼 만들어 두고 그날 하루 같은 목록을 보여준다. */
@Entity
@Table(name = "lead_recommendation",
        uniqueConstraints = @UniqueConstraint(columnNames = {"recommend_date", "corp_code"}))
public class LeadRecommendation {

    public enum Status { NEW, ADDED, DISMISSED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recommend_date", nullable = false)
    private LocalDate recommendDate;

    @Column(name = "corp_code", nullable = false, length = 8)
    private String corpCode;

    @Column(nullable = false, length = 100)
    private String corpName;

    @Column(length = 6)
    private String stockCode;

    /** Y=유가증권, K=코스닥, N=코넥스, E=기타 */
    @Column(length = 1)
    private String corpCls;

    @Column(length = 100)
    private String ceo;

    @Column(length = 50)
    private String industry;

    @Column(length = 10)
    private String industryCode;

    @Column(length = 300)
    private String address;

    @Column(length = 200)
    private String homepage;

    @Column(length = 50)
    private String phone;

    @Column(nullable = false, length = 300)
    private String reportName;

    @Column(nullable = false, length = 14)
    private String receiptNo;

    @Column(nullable = false)
    private LocalDate reportDate;

    @Column(nullable = false, length = 300)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Status status = Status.NEW;

    @Column(length = 40)
    private String dealId;

    protected LeadRecommendation() {}

    public LeadRecommendation(LocalDate recommendDate, String corpCode, String corpName, String stockCode,
                              String corpCls, String reportName, String receiptNo, LocalDate reportDate, String reason) {
        this.recommendDate = recommendDate;
        this.corpCode = corpCode;
        this.corpName = corpName;
        this.stockCode = stockCode;
        this.corpCls = corpCls;
        this.reportName = reportName;
        this.receiptNo = receiptNo;
        this.reportDate = reportDate;
        this.reason = reason;
    }

    public void applyCompanyInfo(String ceo, String industry, String industryCode, String address, String homepage,
                                 String phone) {
        this.ceo = ceo;
        this.industry = industry;
        this.industryCode = industryCode;
        this.address = address;
        this.homepage = homepage;
        this.phone = phone;
    }

    public void markAdded(String dealId) {
        this.status = Status.ADDED;
        this.dealId = dealId;
    }

    public void dismiss() {
        this.status = Status.DISMISSED;
    }

    public Long getId() { return id; }
    public LocalDate getRecommendDate() { return recommendDate; }
    public String getCorpCode() { return corpCode; }
    public String getCorpName() { return corpName; }
    public String getStockCode() { return stockCode; }
    public String getCorpCls() { return corpCls; }
    public String getCeo() { return ceo; }
    public String getIndustry() { return industry; }
    public String getIndustryCode() { return industryCode; }
    public String getAddress() { return address; }
    public String getHomepage() { return homepage; }
    public String getPhone() { return phone; }
    public String getReportName() { return reportName; }
    public String getReceiptNo() { return receiptNo; }
    public LocalDate getReportDate() { return reportDate; }
    public String getReason() { return reason; }
    public Status getStatus() { return status; }
    public String getDealId() { return dealId; }
}
