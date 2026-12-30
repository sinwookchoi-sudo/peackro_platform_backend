package com.peackro.platform.trading;

import java.util.List;
import org.apache.ibatis.annotations.Param;

/** trading_volume_up 조회 (SQL: resources/mapper/trading/TradingVolumeMapper.xml, SQLite). */
public interface TradingVolumeMapper {

    /**
     * 기간 안에서 minCount 번 이상 등장한 회사. 많이 등장한 순, 같으면 최근 등장 순.
     *
     * @param from 시작일 yyyy-MM-dd (null 이면 제한 없음)
     * @param to   종료일 yyyy-MM-dd (null 이면 제한 없음)
     */
    List<ActiveCompany> findActiveCompanies(@Param("minCount") int minCount, @Param("from") String from,
                                            @Param("to") String to, @Param("limit") int limit);

    /** trading_volume_up 의 실제 컬럼 목록 (매퍼를 실제 테이블에 맞출 때 확인용). */
    List<TableColumn> columns();
}
