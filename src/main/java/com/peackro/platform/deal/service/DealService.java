package com.peackro.platform.deal.service;

import com.peackro.platform.common.NotFoundException;
import com.peackro.platform.deal.domain.Deal;
import com.peackro.platform.deal.domain.Stages;
import com.peackro.platform.deal.dto.AddNoteRequest;
import com.peackro.platform.deal.dto.CreateDealRequest;
import com.peackro.platform.deal.dto.DealResponse;
import com.peackro.platform.deal.dto.FollowUpResponse;
import com.peackro.platform.deal.dto.InsightResponse;
import com.peackro.platform.deal.dto.KpiResponse;
import com.peackro.platform.deal.dto.MetaResponse;
import com.peackro.platform.deal.dto.UndoResponse;
import com.peackro.platform.deal.repository.DealRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class DealService {

    /** 고객·리드 목록 정렬 기준 (프론트엔드 CustomerTable SortKey). */
    public enum SortKey {
        co, ct, st, v, hp, last, ow
    }

    private final DealRepository dealRepository;
    private final HistoryService historyService;
    private final InsightService insightService;
    private final Clock clock;

    public DealService(DealRepository dealRepository, HistoryService historyService, InsightService insightService,
                       Clock clock) {
        this.dealRepository = dealRepository;
        this.historyService = historyService;
        this.insightService = insightService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<DealResponse> list(String q, Integer st, String ow, SortKey sort, String dir) {
        LocalDate today = today();
        String query = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        Comparator<Deal> cmp = comparator(sort == null ? SortKey.v : sort, today);
        if (dir == null ? sort == null || defaultDesc(sort) : "desc".equalsIgnoreCase(dir)) cmp = cmp.reversed();

        return dealRepository.findAllWithLogs().stream()
                .filter(d -> query.isEmpty() || String.join(" ", d.getCompany(), d.getContactName(), d.getIndustry(),
                        d.getContactTitle()).toLowerCase(Locale.ROOT).contains(query))
                .filter(d -> st == null || d.getStage() == st)
                .filter(d -> ow == null || ow.isBlank() || d.getOwner().equals(ow))
                .sorted(cmp)
                .map(d -> DealResponse.from(d, today))
                .toList();
    }

    @Transactional(readOnly = true)
    public DealResponse get(String id) {
        return DealResponse.from(find(id), today());
    }

    @Transactional(readOnly = true)
    public InsightResponse insights(String id) {
        return insightService.insights(find(id), today());
    }

    public DealResponse create(CreateDealRequest req) {
        return create(req, "", "리드 등록", "리드 추가");
    }

    /**
     * 리드 추가. 외부 출처(DART 추천 등)에서 들어온 리드는 최근 메모와 첫 활동 기록을 지정할 수 있다.
     */
    public DealResponse create(CreateDealRequest req, String memo, String firstLog, String historyLabel) {
        Stages.validate(req.st());
        historyService.record(historyLabel);
        LocalDate today = today();
        String industry = req.ind() == null || req.ind().isBlank() ? "기타" : req.ind().trim();
        Deal d = new Deal(newId(), req.co().trim(), req.ct().trim(), req.ti() == null ? "" : req.ti().trim(),
                industry, req.v(), req.st(), req.ow().trim(), today, 60, memo);
        d.addLog(today, firstLog);
        return DealResponse.from(dealRepository.save(d), today);
    }

    /** 이미 파이프라인에 있는 회사 이름 (비교용으로 정규화). */
    @Transactional(readOnly = true)
    public java.util.Set<String> existingCompanyKeys() {
        return dealRepository.findAll().stream().map(d -> companyKey(d.getCompany()))
                .collect(java.util.stream.Collectors.toSet());
    }

    /** "(주)한빛물류", "주식회사 한빛물류", "한빛 물류" 를 같은 회사로 본다. */
    public static String companyKey(String name) {
        return name.replace("주식회사", "").replace("(주)", "").replace("㈜", "").replaceAll("\\s+", "")
                .toLowerCase(Locale.ROOT);
    }

    public DealResponse move(String id, int stage) {
        Stages.validate(stage);
        Deal d = find(id);
        if (d.getStage() != stage) {
            historyService.record(d.getCompany() + " 단계 변경");
            d.moveTo(stage, today());
        }
        return DealResponse.from(d, today());
    }

    public DealResponse addNote(String id, AddNoteRequest req) {
        Deal d = find(id);
        historyService.record(d.getCompany() + " 메모");
        d.addNote(req.t().trim(), today());
        return DealResponse.from(d, today());
    }

    /** 재연락 필요 딜: 진행 중이면서 15일 이상 무연락, 무연락 기간이 긴 순. */
    @Transactional(readOnly = true)
    public FollowUpResponse followUps() {
        LocalDate today = today();
        List<DealResponse> deals = dealRepository.findAllWithLogs().stream()
                .filter(d -> d.needsFollowUp(today))
                .sorted(Comparator.comparingLong((Deal d) -> d.daysSinceLastContact(today)).reversed())
                .map(d -> DealResponse.from(d, today))
                .toList();
        return new FollowUpResponse(Stages.FOLLOW_UP_DAYS, deals.size(), deals);
    }

    /** 재연락 완료 기록. */
    public DealResponse markContacted(String id) {
        Deal d = find(id);
        historyService.record(d.getCompany() + " 재연락");
        d.markContacted(today());
        return DealResponse.from(d, today());
    }

    public void delete(String id) {
        Deal d = find(id);
        historyService.record(d.getCompany() + " 삭제");
        dealRepository.delete(d);
    }

    public UndoResponse undo() {
        String label = historyService.undo();
        return new UndoResponse(label, historyService.canUndo(), list(null, null, null, null, null));
    }

    /** 샘플 데이터로 초기화하고 되돌리기 기록도 비운다. */
    public List<DealResponse> resetToSample() {
        dealRepository.deleteAll();
        dealRepository.flush();
        historyService.clear();
        dealRepository.saveAll(SampleData.deals(today()));
        return list(null, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public KpiResponse kpis() {
        LocalDate today = today();
        List<Deal> all = dealRepository.findAll();
        List<Deal> open = all.stream().filter(Deal::isOpen).toList();
        List<Deal> won = all.stream().filter(Deal::isWon).toList();
        long pipeline = open.stream().mapToLong(Deal::getAmount).sum();
        double weighted = open.stream().mapToDouble(d -> d.getAmount() * Stages.of(d.getStage()).p() / 100.0).sum();
        long risk = open.stream().filter(d -> d.isRisky(today)).count();
        long followUp = open.stream().filter(d -> d.needsFollowUp(today)).count();
        return new KpiResponse(pipeline, open.size(), Math.round(weighted),
                won.stream().mapToLong(Deal::getAmount).sum(), won.size(), risk, followUp);
    }

    @Transactional(readOnly = true)
    public MetaResponse meta() {
        List<String> industries = dealRepository.findAll().stream().map(Deal::getIndustry).distinct().sorted().toList();
        return new MetaResponse(Stages.ALL, Stages.WON, Stages.FOLLOW_UP_DAYS, Stages.OWNERS, industries);
    }

    private Deal find(String id) {
        return dealRepository.findById(id).orElseThrow(() -> new NotFoundException("딜을 찾을 수 없습니다: " + id));
    }

    private String newId() {
        long t = clock.millis();
        while (dealRepository.existsById("d" + t)) t++;
        return "d" + t;
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static boolean defaultDesc(SortKey k) {
        return k == SortKey.v || k == SortKey.hp || k == SortKey.st;
    }

    private static Comparator<Deal> comparator(SortKey k, LocalDate today) {
        Function<Deal, Comparable> key = switch (k) {
            case co -> Deal::getCompany;
            case ct -> Deal::getContactName;
            case st -> Deal::getStage;
            case v -> Deal::getAmount;
            case hp -> Deal::getHealth;
            case last -> d -> d.daysSinceLastContact(today);
            case ow -> Deal::getOwner;
        };
        @SuppressWarnings("unchecked")
        Comparator<Deal> c = Comparator.comparing(d -> (Comparable<Object>) key.apply(d));
        return c;
    }
}
