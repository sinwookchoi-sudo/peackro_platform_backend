package com.peackro.platform.lead.service;

import java.util.List;
import java.util.Optional;

/**
 * 공시 제목으로 영업 기회를 판단한다.
 * 사업 확장 신호가 있는 공시는 추천 이유를 붙이고, 부정적인 공시를 낸 기업은 후보에서 뺀다.
 */
final class DisclosureSignals {

    private record Signal(List<String> keywords, String reason) {}

    /** 위에 있을수록 우선순위가 높다. */
    private static final List<Signal> SIGNALS = List.of(
            new Signal(List.of("단일판매", "공급계약"), "대규모 공급계약 체결: 사업 확대로 협력사·솔루션 수요 가능성"),
            new Signal(List.of("신규시설투자", "시설투자"), "신규 시설투자 결정: 설비·운영 솔루션 수요 예상"),
            new Signal(List.of("유형자산양수", "유형자산 양수"), "유형자산 취득: 사업장 확장 중"),
            new Signal(List.of("타법인주식", "출자증권"), "타법인 지분 취득: 신규 사업 확장 중"),
            new Signal(List.of("영업양수"), "영업 양수 결정: 사업 인수로 시스템 통합 수요"),
            new Signal(List.of("합병", "분할"), "합병·분할 결정: 조직·시스템 재편 수요"),
            new Signal(List.of("유상증자"), "유상증자 결정: 자금 확보 후 투자 집행 가능성"),
            new Signal(List.of("전환사채", "신주인수권부사채", "교환사채"), "사채 발행으로 투자 자금 확보"));

    private static final List<String> NEGATIVE = List.of(
            "소송", "부도", "회생", "파산", "해산", "감자", "횡령", "배임", "불성실", "상장폐지", "거래정지", "매매거래정지",
            "관리종목", "영업정지", "감사의견", "투자주의", "투자경고", "투자위험", "조회공시", "풍문");

    private DisclosureSignals() {}

    static boolean isNegative(String reportName) {
        return NEGATIVE.stream().anyMatch(reportName::contains);
    }

    /** 영업 기회 신호의 우선순위 (낮을수록 우선). 신호가 없으면 비어 있다. */
    static Optional<Integer> priority(String reportName) {
        String name = reportName.replace(" ", "");
        for (int i = 0; i < SIGNALS.size(); i++) {
            if (SIGNALS.get(i).keywords().stream().anyMatch(k -> name.contains(k.replace(" ", "")))) {
                return Optional.of(i);
            }
        }
        return Optional.empty();
    }

    static String reason(String reportName) {
        return priority(reportName).map(i -> SIGNALS.get(i).reason()).orElse("최근 공시: " + cleanTitle(reportName));
    }

    /** "[기재정정]단일판매ㆍ공급계약체결" → "단일판매ㆍ공급계약체결" */
    static String cleanTitle(String reportName) {
        return reportName.replaceAll("^\\[[^]]*]", "").trim();
    }
}
