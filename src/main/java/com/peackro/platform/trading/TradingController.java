package com.peackro.platform.trading;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Trading", description = "거래량 기반 기업 조회")
@RestController
@RequestMapping("/api/trading")
public class TradingController {

    private final TradingVolumeMapper mapper;

    public TradingController(TradingVolumeMapper mapper) {
        this.mapper = mapper;
    }

    @Operation(summary = "거래가 활발한 기업",
            description = "trading_volume_up 에 minCount 번(기본 2번) 이상 등장한 회사. 많이 등장한 순, 같으면 최근 등장 순.")
    @GetMapping("/active-companies")
    public List<ActiveCompany> activeCompanies(
            @Parameter(description = "최소 등장 횟수 (2 이상)") @RequestParam(defaultValue = "2") int minCount,
            @Parameter(description = "시작일 (yyyy-MM-dd)") @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "종료일 (yyyy-MM-dd)") @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "최대 건수 (1~500)") @RequestParam(defaultValue = "100") int limit) {
        if (minCount < 2) throw new IllegalArgumentException("minCount 는 2 이상이어야 합니다.");
        if (limit < 1 || limit > 500) throw new IllegalArgumentException("limit 는 1~500 사이여야 합니다.");
        if (from != null && to != null && from.isAfter(to)) throw new IllegalArgumentException("from 이 to 보다 늦습니다.");
        return mapper.findActiveCompanies(minCount, from, to, limit);
    }
}
