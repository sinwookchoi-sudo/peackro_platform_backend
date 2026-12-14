package com.peackro.platform.deal.web;

import com.peackro.platform.deal.dto.AddNoteRequest;
import com.peackro.platform.deal.dto.CreateDealRequest;
import com.peackro.platform.deal.dto.DealResponse;
import com.peackro.platform.deal.dto.FollowUpResponse;
import com.peackro.platform.deal.dto.InsightResponse;
import com.peackro.platform.deal.dto.MoveStageRequest;
import com.peackro.platform.deal.service.DealService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Deals", description = "딜(고객·리드) 파이프라인")
@RestController
@RequestMapping("/api/deals")
public class DealController {

    private final DealService dealService;

    public DealController(DealService dealService) {
        this.dealService = dealService;
    }

    @Operation(summary = "딜 목록", description = "파이프라인 보드와 고객·리드 표에서 사용. 기본 정렬은 금액 내림차순.")
    @GetMapping
    public List<DealResponse> list(
            @Parameter(description = "회사·담당자·업종·직책 검색어") @RequestParam(required = false) String q,
            @Parameter(description = "단계 index") @RequestParam(required = false) Integer st,
            @Parameter(description = "영업 담당") @RequestParam(required = false) String ow,
            @Parameter(description = "정렬 기준 (co, ct, st, v, hp, last, ow)") @RequestParam(required = false) DealService.SortKey sort,
            @Parameter(description = "asc | desc (생략 시 v·hp·st 는 desc, 나머지는 asc)") @RequestParam(required = false) String dir) {
        return dealService.list(q, st, ow, sort, dir);
    }

    @Operation(summary = "재연락 필요 딜", description = "진행 중이면서 15일 이상 연락하지 않은 딜. 무연락 기간이 긴 순.")
    @GetMapping("/follow-ups")
    public FollowUpResponse followUps() {
        return dealService.followUps();
    }

    @Operation(summary = "딜 상세")
    @GetMapping("/{id}")
    public DealResponse get(@PathVariable String id) {
        return dealService.get(id);
    }

    @Operation(summary = "딜 인사이트와 추천 다음 행동")
    @GetMapping("/{id}/insights")
    public InsightResponse insights(@PathVariable String id) {
        return dealService.insights(id);
    }

    @Operation(summary = "리드 추가")
    @PostMapping
    public ResponseEntity<DealResponse> create(@Valid @RequestBody CreateDealRequest req) {
        DealResponse created = dealService.create(req);
        return ResponseEntity.created(URI.create("/api/deals/" + created.id())).body(created);
    }

    @Operation(summary = "단계 이동", description = "드래그 앤 드롭 또는 상세 패널의 단계 버튼")
    @PatchMapping("/{id}/stage")
    public DealResponse move(@PathVariable String id, @Valid @RequestBody MoveStageRequest req) {
        return dealService.move(id, req.st());
    }

    @Operation(summary = "통화·미팅 메모 기록")
    @PostMapping("/{id}/notes")
    public DealResponse addNote(@PathVariable String id, @Valid @RequestBody AddNoteRequest req) {
        return dealService.addNote(id, req);
    }

    @Operation(summary = "재연락 완료 기록", description = "연락일을 오늘로 갱신하고 활동 기록에 '재연락 완료'를 남긴다.")
    @PostMapping("/{id}/contacted")
    public DealResponse markContacted(@PathVariable String id) {
        return dealService.markContacted(id);
    }

    @Operation(summary = "딜 삭제")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        dealService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "샘플 데이터로 초기화", description = "모든 딜과 되돌리기 기록을 지우고 샘플 딜을 다시 채운다.")
    @PostMapping("/reset")
    public List<DealResponse> reset() {
        return dealService.resetToSample();
    }
}
