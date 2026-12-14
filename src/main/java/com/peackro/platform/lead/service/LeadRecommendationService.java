package com.peackro.platform.lead.service;

import com.peackro.platform.common.ConflictException;
import com.peackro.platform.common.NotFoundException;
import com.peackro.platform.deal.dto.CreateDealRequest;
import com.peackro.platform.deal.dto.DealResponse;
import com.peackro.platform.deal.service.DealService;
import com.peackro.platform.lead.dart.DartClient;
import com.peackro.platform.lead.dart.DartCompany;
import com.peackro.platform.lead.dart.DartDisclosure;
import com.peackro.platform.lead.dart.DartProperties;
import com.peackro.platform.lead.domain.LeadRecommendation;
import com.peackro.platform.lead.dto.AcceptRecommendationRequest;
import com.peackro.platform.lead.dto.RecommendationResponse;
import com.peackro.platform.lead.dto.TodayRecommendationsResponse;
import com.peackro.platform.lead.repository.LeadRecommendationRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * DART 최근 공시로 매일 새 리드를 추천한다.
 * <ol>
 *   <li>최근 {@code lookbackDays}일 동안의 주요사항보고(B)·거래소공시(I)를 가져온다.</li>
 *   <li>상장사(유가증권·코스닥)만 남기고, 부정적인 공시를 낸 회사, 이미 파이프라인에 있는 회사,
 *       예전에 추천했던 회사는 뺀다.</li>
 *   <li>공급계약·시설투자 같은 사업 확장 신호가 강한 순, 최신 공시 순으로 {@code dailyCount}개를 고른다.</li>
 *   <li>기업개황(대표자·업종·주소·홈페이지·전화)을 붙여 저장한다. 같은 날에는 저장된 목록을 그대로 보여준다.</li>
 * </ol>
 */
@Service
@Transactional
public class LeadRecommendationService {

    private static final Logger log = LoggerFactory.getLogger(LeadRecommendationService.class);
    private static final List<String> DISCLOSURE_TYPES = List.of("B", "I");
    private static final Set<String> LISTED = Set.of("Y", "K");

    private final LeadRecommendationRepository repository;
    private final DartClient dart;
    private final DartProperties props;
    private final DealService dealService;
    private final Clock clock;

    public LeadRecommendationService(LeadRecommendationRepository repository, DartClient dart, DartProperties props,
                                     DealService dealService, Clock clock) {
        this.repository = repository;
        this.dart = dart;
        this.props = props;
        this.dealService = dealService;
        this.clock = clock;
    }

    /** 오늘의 추천 리드. 처음 조회할 때 DART 에서 만들고, 이후에는 저장된 목록을 돌려준다. */
    public synchronized TodayRecommendationsResponse today() {
        LocalDate today = LocalDate.now(clock);
        List<LeadRecommendation> saved = repository.findByRecommendDateOrderByIdAsc(today);
        if (saved.isEmpty()) {
            if (!dart.isConfigured()) {
                return new TodayRecommendationsResponse(today, false,
                        "DART API 인증키가 설정되지 않았습니다. 환경변수 DART_API_KEY 에 OpenDART 인증키를 넣고 서버를 다시 시작하세요.",
                        List.of());
            }
            saved = generate(today);
        }
        String message = saved.isEmpty() ? "최근 " + props.lookbackDays() + "일 동안 추천할 만한 새 공시가 없습니다." : null;
        return new TodayRecommendationsResponse(today, true, message,
                saved.stream().map(RecommendationResponse::from).toList());
    }

    /** 추천 리드를 파이프라인에 추가한다. */
    public DealResponse accept(Long id, AcceptRecommendationRequest req) {
        LeadRecommendation r = find(id);
        if (r.getStatus() == LeadRecommendation.Status.ADDED) {
            throw new ConflictException(r.getCorpName() + "은(는) 이미 리드로 추가했습니다.");
        }
        String ceo = r.getCeo() == null || r.getCeo().isBlank() ? "대표자 미확인" : truncate(r.getCeo(), 50);
        var create = new CreateDealRequest(truncate(r.getCorpName(), 100), ceo, "대표이사",
                r.getIndustry() == null ? "기타" : r.getIndustry(),
                req.v() == null ? 50L : req.v(), req.st() == null ? 0 : req.st(), req.ow());
        String firstLog = "DART 추천 리드 등록 · " + DisclosureSignals.cleanTitle(r.getReportName())
                + " (" + r.getReportDate().format(DateTimeFormatter.ofPattern("M/d")) + " 공시)";
        DealResponse deal = dealService.create(create, r.getReason(), truncate(firstLog, 1000),
                r.getCorpName() + " 추천 리드 추가");
        r.markAdded(deal.id());
        return deal;
    }

    /** 관심 없는 추천을 제외 표시한다. */
    public RecommendationResponse dismiss(Long id) {
        LeadRecommendation r = find(id);
        if (r.getStatus() == LeadRecommendation.Status.NEW) r.dismiss();
        return RecommendationResponse.from(r);
    }

    /** 평일 아침에 미리 만들어 둔다 (app.dart.prefetch-cron). */
    public void prefetch() {
        if (!dart.isConfigured()) return;
        try {
            int n = today().items().size();
            log.info("오늘의 DART 추천 리드 {}건 준비", n);
        } catch (RuntimeException e) {
            log.warn("DART 추천 리드 미리 만들기 실패: {}", e.getMessage());
        }
    }

    private List<LeadRecommendation> generate(LocalDate today) {
        LocalDate from = today.minusDays(props.lookbackDays());
        List<DartDisclosure> all = DISCLOSURE_TYPES.stream()
                .flatMap(t -> dart.disclosures(from, today, t).stream())
                .toList();

        Set<String> excludedCorps = new HashSet<>(repository.findAllCorpCodes());
        Set<String> existingCompanies = dealService.existingCompanyKeys();
        all.stream().filter(d -> DisclosureSignals.isNegative(d.reportName()))
                .forEach(d -> excludedCorps.add(d.corpCode()));

        // 회사별로 가장 좋은 공시 하나만 남긴다.
        Map<String, DartDisclosure> bestByCorp = new LinkedHashMap<>();
        all.stream()
                .filter(d -> d.corpCode() != null && d.reportName() != null && d.receiptNo() != null)
                .filter(d -> LISTED.contains(d.corpCls()))
                .filter(d -> !excludedCorps.contains(d.corpCode()))
                .filter(d -> !existingCompanies.contains(DealService.companyKey(d.corpName())))
                .sorted(ranking())
                .forEach(d -> bestByCorp.putIfAbsent(d.corpCode(), d));

        List<LeadRecommendation> picked = new ArrayList<>();
        for (DartDisclosure d : bestByCorp.values()) {
            if (picked.size() >= props.dailyCount()) break;
            LeadRecommendation r = new LeadRecommendation(today, d.corpCode(), d.corpName(), blankToNull(d.stockCode()),
                    d.corpCls(), d.reportName(), d.receiptNo(), parseDate(d.receiptDate(), today),
                    DisclosureSignals.reason(d.reportName()));
            dart.company(d.corpCode()).ifPresent(c -> applyCompany(r, c));
            picked.add(r);
        }
        return repository.saveAll(picked);
    }

    /** 사업 확장 신호가 있는 공시 먼저(우선순위 순), 그다음 최신 공시 순. */
    private static Comparator<DartDisclosure> ranking() {
        Comparator<DartDisclosure> bySignal = Comparator.comparingInt(
                d -> DisclosureSignals.priority(d.reportName()).orElse(Integer.MAX_VALUE));
        Comparator<DartDisclosure> byNewest = Comparator.comparing(
                (DartDisclosure d) -> Optional.ofNullable(d.receiptNo()).orElse("")).reversed();
        return bySignal.thenComparing(byNewest);
    }

    private static void applyCompany(LeadRecommendation r, DartCompany c) {
        r.applyCompanyInfo(truncate(blankToNull(c.ceoName()), 100), Industries.fromKsic(c.industryCode()),
                truncate(blankToNull(c.industryCode()), 10), truncate(blankToNull(c.address()), 300),
                truncate(homepage(c.homepage()), 200), truncate(blankToNull(c.phone()), 50));
    }

    private static String homepage(String url) {
        String u = blankToNull(url);
        if (u == null) return null;
        return u.startsWith("http://") || u.startsWith("https://") ? u : "http://" + u;
    }

    private static LocalDate parseDate(String yyyyMMdd, LocalDate fallback) {
        try {
            return LocalDate.parse(yyyyMMdd, DateTimeFormatter.BASIC_ISO_DATE);
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private LeadRecommendation find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("추천 리드를 찾을 수 없습니다: " + id));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
