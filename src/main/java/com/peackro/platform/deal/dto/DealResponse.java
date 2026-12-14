package com.peackro.platform.deal.dto;

import com.peackro.platform.deal.domain.ActivityLog;
import com.peackro.platform.deal.domain.Deal;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/**
 * 딜 응답. 필드 이름은 프론트엔드 {@code Deal} 타입(src/lib/deals.ts)과 동일하다.
 */
@Schema(description = "딜(고객·리드)")
public record DealResponse(
        @Schema(description = "딜 ID", example = "d1") String id,
        @Schema(description = "회사", example = "한빛물류") String co,
        @Schema(description = "담당자", example = "정우성") String ct,
        @Schema(description = "직책", example = "물류팀장") String ti,
        @Schema(description = "업종", example = "물류") String ind,
        @Schema(description = "예상 금액 (백만원)", example = "180") long v,
        @Schema(description = "단계 index (0=리드, 1=미팅, 2=제안, 3=협상, 4=계약)", example = "3") int st,
        @Schema(description = "영업 담당", example = "김서연") String ow,
        @Schema(description = "마지막 연락 후 일수", example = "2") long last,
        @Schema(description = "건강도 0~100", example = "82") int hp,
        @Schema(description = "최근 메모") String memo,
        @Schema(description = "활동 기록 (오래된 순)") List<LogEntry> log,
        @Schema(description = "마지막 연락일 (ISO)", example = "2026-12-12") LocalDate lastContactDate) {

    public record LogEntry(
            @Schema(description = "날짜 (M/D)", example = "12/14") String d,
            @Schema(description = "내용") String t,
            @Schema(description = "날짜 (ISO)") LocalDate date) {

        static LogEntry from(ActivityLog l) {
            return new LogEntry(l.getDate().getMonthValue() + "/" + l.getDate().getDayOfMonth(), l.getText(), l.getDate());
        }
    }

    public static DealResponse from(Deal d, LocalDate today) {
        return new DealResponse(d.getId(), d.getCompany(), d.getContactName(), d.getContactTitle(), d.getIndustry(),
                d.getAmount(), d.getStage(), d.getOwner(), d.daysSinceLastContact(today), d.getHealth(), d.getMemo(),
                d.getLogs().stream().map(LogEntry::from).toList(), d.getLastContactDate());
    }
}
