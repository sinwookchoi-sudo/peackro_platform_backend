package com.peackro.platform.lead.web;

import com.peackro.platform.deal.dto.DealResponse;
import com.peackro.platform.lead.dto.AcceptRecommendationRequest;
import com.peackro.platform.lead.dto.RecommendationResponse;
import com.peackro.platform.lead.dto.TodayRecommendationsResponse;
import com.peackro.platform.lead.service.LeadRecommendationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Lead recommendations", description = "DART 공시 기반 새 리드 추천 (매일 5개)")
@RestController
@RequestMapping("/api/lead-recommendations")
public class LeadRecommendationController {

    private final LeadRecommendationService service;

    public LeadRecommendationController(LeadRecommendationService service) {
        this.service = service;
    }

    @Operation(summary = "오늘의 추천 리드",
            description = "DART 최근 공시를 바탕으로 하루 5개를 추천한다. 같은 날에는 같은 목록. DART 호출 실패 시 502.")
    @GetMapping("/today")
    public TodayRecommendationsResponse today() {
        return service.today();
    }

    @Operation(summary = "추천 리드를 파이프라인에 추가", description = "회사·대표자·업종은 DART 정보로 채운다. 되돌리기 가능.")
    @PostMapping("/{id}/accept")
    public ResponseEntity<DealResponse> accept(@PathVariable Long id, @Valid @RequestBody AcceptRecommendationRequest req) {
        DealResponse deal = service.accept(id, req);
        return ResponseEntity.created(URI.create("/api/deals/" + deal.id())).body(deal);
    }

    @Operation(summary = "추천 제외")
    @PostMapping("/{id}/dismiss")
    public RecommendationResponse dismiss(@PathVariable Long id) {
        return service.dismiss(id);
    }
}
