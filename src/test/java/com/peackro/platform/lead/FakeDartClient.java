package com.peackro.platform.lead;

import com.peackro.platform.lead.dart.DartClient;
import com.peackro.platform.lead.dart.DartCompany;
import com.peackro.platform.lead.dart.DartDisclosure;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 테스트용 DART. 공시와 기업개황을 미리 넣어 둔다. */
public class FakeDartClient implements DartClient {

    public boolean configured = true;
    public final Map<String, List<DartDisclosure>> byType = new HashMap<>();
    public final Map<String, DartCompany> companies = new HashMap<>();
    public int listCalls;

    public void reset() {
        configured = true;
        byType.clear();
        companies.clear();
        listCalls = 0;
    }

    public void add(String type, String corpCode, String name, String cls, String report, String rceptNo) {
        byType.computeIfAbsent(type, k -> new ArrayList<>())
                .add(new DartDisclosure(corpCode, name, "000000", cls, report, rceptNo, rceptNo.substring(0, 8)));
    }

    @Override
    public boolean isConfigured() {
        return configured;
    }

    @Override
    public List<DartDisclosure> disclosures(LocalDate from, LocalDate to, String type) {
        listCalls++;
        return byType.getOrDefault(type, List.of());
    }

    @Override
    public Optional<DartCompany> company(String corpCode) {
        return Optional.ofNullable(companies.get(corpCode));
    }
}
