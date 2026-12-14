package com.peackro.platform.deal.service;

import com.peackro.platform.deal.domain.Deal;
import com.peackro.platform.deal.domain.Stages;
import com.peackro.platform.deal.dto.InsightResponse;
import com.peackro.platform.deal.dto.InsightResponse.Signal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/** 딜 인사이트(신호)와 추천 다음 행동 계산. */
@Service
public class InsightService {

    private static final List<String> NEXT_ACTIONS = List.of(
            "첫 미팅 일정 잡기",
            "니즈 정리 후 맞춤 제안서 작성",
            "제안서 리뷰 미팅 진행",
            "최종 조건 정리와 결재 라인 확인");

    public InsightResponse insights(Deal d, LocalDate today) {
        return new InsightResponse(signals(d, today), nextAction(d, today));
    }

    public List<Signal> signals(Deal d, LocalDate today) {
        List<Signal> s = new ArrayList<>();
        long last = d.daysSinceLastContact(today);
        if (d.isWon()) s.add(new Signal("good", "계약 완료. 온보딩과 확장 기회를 확인하세요."));
        if (last >= 14 && d.isOpen()) s.add(new Signal("bad", last + "일 동안 연락 없음"));
        if (d.getHealth() < 45 && d.isOpen()) s.add(new Signal("bad", "딜 건강도 " + d.getHealth() + "점으로 낮음"));
        if (d.getAmount() >= 400 && d.isOpen()) {
            s.add(new Signal("", "대형 딜(" + Money.won(d.getAmount()) + "원). 임원 스폰서 확보 권장"));
        }
        if (d.getHealth() >= 80 && d.isOpen()) s.add(new Signal("good", "구매 신호가 강함"));
        if (!d.getMemo().isEmpty()) s.add(new Signal("", "최근 메모: " + d.getMemo()));
        return s;
    }

    public String nextAction(Deal d, LocalDate today) {
        if (d.getStage() == Stages.WON) return "킥오프 미팅 잡고 성공 지표 합의";
        if (d.daysSinceLastContact(today) >= 14) return d.getContactName() + " " + d.getContactTitle() + "님께 근황 확인 연락";
        return NEXT_ACTIONS.get(d.getStage());
    }
}
