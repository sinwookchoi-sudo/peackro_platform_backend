package com.peackro.platform.lead;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.peackro.platform.lead.dart.DartApiException;
import com.peackro.platform.lead.dart.DartClient;
import com.peackro.platform.lead.dart.DartCompany;
import com.peackro.platform.lead.dart.DartDisclosure;
import com.peackro.platform.lead.repository.LeadRecommendationRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class LeadRecommendationApiTest {

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        FakeDartClient fakeDartClient() {
            return new FakeDartClient();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired FakeDartClient dart;
    @Autowired LeadRecommendationRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        mvc.perform(post("/api/deals/reset"));
        repository.deleteAll();
        dart.reset();
        // 주요사항보고(B)
        dart.add("B", "00000001", "가람전자", "Y", "주요사항보고서(유상증자결정)", "20261210000001");
        dart.add("B", "00000002", "나루바이오", "K", "주요사항보고서(신규시설투자등)", "20261211000002");
        dart.add("B", "00000003", "다솜건설", "K", "주요사항보고서(소송등의제기)", "20261212000003");
        dart.add("B", "00000004", "비상장상사", "E", "주요사항보고서(신규시설투자등)", "20261212000004");
        // 거래소공시(I)
        dart.add("I", "00000005", "라온로보틱스", "K", "단일판매ㆍ공급계약체결", "20261212000005");
        dart.add("I", "00000003", "다솜건설", "K", "단일판매ㆍ공급계약체결", "20261212000006");
        dart.add("I", "00000006", "마루식품", "Y", "기업설명회(IR)개최", "20261213000007");
        dart.add("I", "00000007", "(주)한빛물류", "Y", "단일판매ㆍ공급계약체결", "20261213000008"); // 이미 딜에 있음
        dart.add("I", "00000008", "바다에너지", "Y", "타법인주식및출자증권취득결정", "20261209000009");
        dart.add("I", "00000009", "사랑정보", "K", "[기재정정]단일판매ㆍ공급계약체결", "20261211000010");
        dart.add("I", "00000010", "아라소프트", "K", "기타경영사항(자율공시)", "20261214000011");
        dart.companies.put("00000005", new DartCompany("000", "정상", "라온로보틱스", "김대표", "K",
                "경기도 성남시 분당구", "www.raon.example", "031-000-0000", "29271"));
        dart.companies.put("00000002", new DartCompany("000", "정상", "나루바이오", "이대표", "K",
                "서울특별시 강남구", "https://naru.example", "02-000-0000", "21102"));
    }

    @Test
    void picksFiveListedCompaniesBySignalStrengthAndFreshness() throws Exception {
        mvc.perform(get("/api/lead-recommendations/today"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configured").value(true))
                .andExpect(jsonPath("$.items", hasSize(5)))
                // 공급계약 (최신 순) → 시설투자 → 타법인주식 → 유상증자
                .andExpect(jsonPath("$.items[0].corpName").value("라온로보틱스"))
                .andExpect(jsonPath("$.items[0].ceo").value("김대표"))
                .andExpect(jsonPath("$.items[0].industry").value("제조"))
                .andExpect(jsonPath("$.items[0].homepage").value("http://www.raon.example"))
                .andExpect(jsonPath("$.items[0].market").value("코스닥"))
                .andExpect(jsonPath("$.items[0].reason").value("대규모 공급계약 체결: 사업 확대로 협력사·솔루션 수요 가능성"))
                .andExpect(jsonPath("$.items[0].dartUrl").value("https://dart.fss.or.kr/dsaf001/main.do?rcpNo=20261212000005"))
                .andExpect(jsonPath("$.items[0].status").value("NEW"))
                .andExpect(jsonPath("$.items[1].corpName").value("사랑정보"))
                .andExpect(jsonPath("$.items[2].corpName").value("나루바이오"))
                .andExpect(jsonPath("$.items[2].industry").value("제약"))
                .andExpect(jsonPath("$.items[3].corpName").value("바다에너지"))
                .andExpect(jsonPath("$.items[4].corpName").value("가람전자"));
    }

    @Test
    void sameListAllDayWithoutCallingDartAgain() throws Exception {
        mvc.perform(get("/api/lead-recommendations/today"));
        int calls = dart.listCalls;
        dart.byType.clear();
        mvc.perform(get("/api/lead-recommendations/today"))
                .andExpect(jsonPath("$.items", hasSize(5)))
                .andExpect(jsonPath("$.items[0].corpName").value("라온로보틱스"));
        assertThat(dart.listCalls).isEqualTo(calls);
    }

    @Test
    void acceptCreatesDealWithDartInfoAndCanBeUndone() throws Exception {
        String id = firstId();
        mvc.perform(post("/api/lead-recommendations/" + id + "/accept").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ow\":\"박준호\",\"v\":200}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.co").value("라온로보틱스"))
                .andExpect(jsonPath("$.ct").value("김대표"))
                .andExpect(jsonPath("$.ti").value("대표이사"))
                .andExpect(jsonPath("$.ind").value("제조"))
                .andExpect(jsonPath("$.v").value(200))
                .andExpect(jsonPath("$.st").value(0))
                .andExpect(jsonPath("$.ow").value("박준호"))
                .andExpect(jsonPath("$.memo").value("대규모 공급계약 체결: 사업 확대로 협력사·솔루션 수요 가능성"))
                .andExpect(jsonPath("$.log[0].t").value("DART 추천 리드 등록 · 단일판매ㆍ공급계약체결 (12/12 공시)"));
        mvc.perform(get("/api/deals")).andExpect(jsonPath("$", hasSize(19)));
        mvc.perform(get("/api/lead-recommendations/today"))
                .andExpect(jsonPath("$.items[0].status").value("ADDED"))
                .andExpect(jsonPath("$.items[0].dealId").isNotEmpty());
        mvc.perform(post("/api/lead-recommendations/" + id + "/accept").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ow\":\"박준호\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/history/undo")).andExpect(jsonPath("$.label").value("라온로보틱스 추천 리드 추가"));
    }

    @Test
    void dismissMarksRecommendation() throws Exception {
        String id = firstId();
        mvc.perform(post("/api/lead-recommendations/" + id + "/dismiss"))
                .andExpect(jsonPath("$.status").value("DISMISSED"));
        mvc.perform(post("/api/lead-recommendations/999999/dismiss")).andExpect(status().isNotFound());
    }

    @Test
    void notConfiguredReturnsGuidance() throws Exception {
        dart.configured = false;
        mvc.perform(get("/api/lead-recommendations/today"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configured").value(false))
                .andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void dartFailureIs502AndNothingIsSaved() throws Exception {
        DartClient failing = new FakeDartClient() {
            @Override
            public List<DartDisclosure> disclosures(LocalDate f, LocalDate t, String type) {
                throw new DartApiException("DART API 오류 [020] 요청 제한을 초과하였습니다.");
            }
        };
        var service = new com.peackro.platform.lead.service.LeadRecommendationService(repository, failing,
                new com.peackro.platform.lead.dart.DartProperties("k", null, 5, 7, null), null,
                java.time.Clock.systemDefaultZone());
        org.assertj.core.api.Assertions.assertThatThrownBy(service::today).isInstanceOf(DartApiException.class);
        assertThat(repository.count()).isZero();
    }

    private String firstId() throws Exception {
        String body = mvc.perform(get("/api/lead-recommendations/today")).andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(body, "$.items[0].id").toString();
    }
}
