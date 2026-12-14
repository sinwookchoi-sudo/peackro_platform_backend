package com.peackro.platform.deal.service;

import com.peackro.platform.deal.domain.Deal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 프론트엔드 SEED 와 같은 가상의 샘플 딜. */
public final class SampleData {

    private record Row(String co, String ct, String ti, String ind, long v, int st, String ow, int last, int hp,
                       String memo) {}

    private static final List<Row> ROWS = List.of(
            new Row("한빛물류", "정우성", "물류팀장", "물류", 180, 3, "김서연", 2, 82, "회의록에서 예산 확정 언급"),
            new Row("누리헬스케어", "오지민", "구매 이사", "헬스케어", 420, 3, "박준호", 9, 64, "경쟁사 견적 비교 중"),
            new Row("다온테크", "서강민", "CTO", "IT 서비스", 95, 2, "이하늘", 4, 71, "기술 검토 요청"),
            new Row("푸른에너지", "윤채원", "사업개발 매니저", "에너지", 650, 2, "김서연", 18, 38, "의사결정자 미팅 미확보"),
            new Row("미래로교육", "한도윤", "운영 본부장", "교육", 60, 1, "최민재", 5, 77, "데모 일정 조율 중"),
            new Row("세움건설", "배지훈", "기획실장", "건설", 300, 1, "박준호", 21, 33, "두 번 연속 미팅 연기"),
            new Row("라온푸드", "신예린", "마케팅 팀장", "식품", 45, 0, "이하늘", 1, 60, "웨비나 참석 후 문의"),
            new Row("가온모빌리티", "문태양", "전략 이사", "모빌리티", 220, 0, "최민재", 3, 55, "아웃바운드 응답"),
            new Row("청솔제약", "류하은", "IT 기획", "제약", 510, 3, "김서연", 6, 88, "법무 검토만 남음"),
            new Row("별빛리테일", "장민서", "영업 본부장", "유통", 130, 2, "최민재", 11, 58, "제안서 피드백 대기"),
            new Row("하람금융", "권도현", "디지털 전략", "금융", 780, 1, "박준호", 7, 69, "보안 심사 서류 요청"),
            new Row("초록농산", "임수아", "대표", "농업", 30, 0, "이하늘", 27, 22, "첫 연락 후 무응답"),
            new Row("단비소프트", "조현우", "개발 리드", "IT 서비스", 75, 4, "이하늘", 2, 95, "계약 체결 완료"),
            new Row("바른회계법인", "홍지아", "파트너", "전문 서비스", 140, 4, "김서연", 12, 90, "계약 체결 완료"),
            new Row("솔빛화학", "노승민", "조달 팀장", "제조", 360, 2, "박준호", 15, 45, "예산 다음 분기로 이월 가능성"),
            new Row("해밀호텔", "강유나", "총지배인", "숙박", 85, 1, "최민재", 3, 73, "현장 방문 확정"),
            new Row("나래항공부품", "송재원", "품질 이사", "제조", 240, 0, "김서연", 8, 50, "전시회 명함 리드"),
            new Row("은하미디어", "유다인", "콘텐츠 본부장", "미디어", 110, 3, "이하늘", 4, 79, "최종 단가 협의 중"));

    private SampleData() {}

    public static List<Deal> deals(LocalDate today) {
        List<Deal> out = new ArrayList<>();
        for (int i = 0; i < ROWS.size(); i++) {
            Row r = ROWS.get(i);
            LocalDate lastContact = today.minusDays(r.last());
            Deal d = new Deal("d" + (i + 1), r.co(), r.ct(), r.ti(), r.ind(), r.v(), r.st(), r.ow(), lastContact,
                    r.hp(), r.memo());
            d.addLog(lastContact, r.memo());
            out.add(d);
        }
        return out;
    }
}
