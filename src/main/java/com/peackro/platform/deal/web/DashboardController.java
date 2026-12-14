package com.peackro.platform.deal.web;

import com.peackro.platform.deal.dto.HistoryResponse;
import com.peackro.platform.deal.dto.KpiResponse;
import com.peackro.platform.deal.dto.MetaResponse;
import com.peackro.platform.deal.dto.UndoResponse;
import com.peackro.platform.deal.service.DealService;
import com.peackro.platform.deal.service.HistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Dashboard", description = "KPI, 기준 정보, 되돌리기")
@RestController
@RequestMapping("/api")
public class DashboardController {

    private final DealService dealService;
    private final HistoryService historyService;

    public DashboardController(DealService dealService, HistoryService historyService) {
        this.dealService = dealService;
        this.historyService = historyService;
    }

    @Operation(summary = "상단 KPI")
    @GetMapping("/kpis")
    public KpiResponse kpis() {
        return dealService.kpis();
    }

    @Operation(summary = "기준 정보", description = "단계(이름·확률), 영업 담당 목록, 업종 목록")
    @GetMapping("/meta")
    public MetaResponse meta() {
        return dealService.meta();
    }

    @Operation(summary = "되돌리기 기록")
    @GetMapping("/history")
    public HistoryResponse history() {
        return historyService.list();
    }

    @Operation(summary = "마지막 변경 되돌리기", description = "복원된 전체 딜 목록을 돌려준다. 기록이 없으면 409.")
    @PostMapping("/history/undo")
    public UndoResponse undo() {
        return dealService.undo();
    }
}
