package com.peackro.platform.lead.dart;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** OpenDART API. 테스트에서는 가짜 구현으로 바꿔 끼운다. */
public interface DartClient {

    boolean isConfigured();

    /**
     * 기간 내 공시 목록.
     *
     * @param disclosureType 공시유형 (B=주요사항보고, I=거래소공시 등)
     */
    List<DartDisclosure> disclosures(LocalDate from, LocalDate to, String disclosureType);

    Optional<DartCompany> company(String corpCode);
}
