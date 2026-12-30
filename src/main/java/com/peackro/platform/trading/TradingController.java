package com.peackro.platform.trading;

import com.peackro.platform.common.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Trading", description = "거래량 기반 기업 조회 (SQLite 거래 DB)")
@RestController
@RequestMapping("/api/trading")
public class TradingController {

    private static final Logger log = LoggerFactory.getLogger(TradingController.class);

    private final TradingVolumeMapper mapper;
    private final TradingDbProperties db;

    public TradingController(TradingVolumeMapper mapper, TradingDbProperties db) {
        this.mapper = mapper;
        this.db = db;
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
        return mapper.findActiveCompanies(minCount, from == null ? null : from.toString(),
                to == null ? null : to.toString(), limit);
    }

    @Operation(summary = "trading_volume_up 컬럼 목록", description = "매퍼 SQL을 실제 테이블에 맞출 때 확인용. 테이블이 없으면 빈 목록.")
    @GetMapping("/columns")
    public List<TableColumn> columns() {
        return mapper.columns();
    }

    /** 거래 DB 파일을 못 열거나, 테이블·컬럼이 없을 때 */
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse> dbError(DataAccessException e) {
        String cause = e.getMostSpecificCause().getMessage();
        log.warn("거래 DB 조회 실패 ({}): {}", db.url(), cause);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ErrorResponse.of(503, "Service Unavailable",
                "거래 DB를 조회할 수 없습니다. DB 경로(" + db.url() + ")와 trading_volume_up 테이블·컬럼을 확인하세요. 원인: " + cause));
    }
}
