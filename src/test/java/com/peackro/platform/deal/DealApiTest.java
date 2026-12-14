package com.peackro.platform.deal;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class DealApiTest {

    @Autowired
    MockMvc mvc;

    @BeforeEach
    void reset() throws Exception {
        mvc.perform(post("/api/deals/reset")).andExpect(status().isOk());
    }

    @Test
    void listsSampleDealsSortedByAmountDesc() throws Exception {
        mvc.perform(get("/api/deals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(18)))
                .andExpect(jsonPath("$[0].co").value("하람금융"))
                .andExpect(jsonPath("$[0].v").value(780));
    }

    @Test
    void filtersBySearchStageAndOwner() throws Exception {
        mvc.perform(get("/api/deals").param("q", "IT 서비스"))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/deals").param("st", "4"))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/deals").param("ow", "김서연").param("sort", "co").param("dir", "asc"))
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].co").value("나래항공부품"));
    }

    @Test
    void returnsDealInFrontendShape() throws Exception {
        mvc.perform(get("/api/deals/d1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("d1"))
                .andExpect(jsonPath("$.ct").value("정우성"))
                .andExpect(jsonPath("$.st").value(3))
                .andExpect(jsonPath("$.last").value(2))
                .andExpect(jsonPath("$.hp").value(82))
                .andExpect(jsonPath("$.log", hasSize(1)))
                .andExpect(jsonPath("$.log[0].t").value("회의록에서 예산 확정 언급"));
    }

    @Test
    void unknownDealIs404() throws Exception {
        mvc.perform(get("/api/deals/nope")).andExpect(status().isNotFound());
    }

    @Test
    void createsMovesNotesAndUndoes() throws Exception {
        String body = """
                {"co":"새벽상사","ct":"김하나","ti":"구매 팀장","ind":"","v":50,"st":0,"ow":"김서연"}
                """;
        String location = mvc.perform(post("/api/deals").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.ind").value("기타"))
                .andExpect(jsonPath("$.hp").value(60))
                .andExpect(jsonPath("$.log[0].t").value("리드 등록"))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(patch(location + "/stage").contentType(MediaType.APPLICATION_JSON).content("{\"st\":4}"))
                .andExpect(jsonPath("$.st").value(4))
                .andExpect(jsonPath("$.hp").value(90))
                .andExpect(jsonPath("$.log[1].t").value("단계 변경: 계약"));

        mvc.perform(post(location + "/notes").contentType(MediaType.APPLICATION_JSON).content("{\"t\":\"킥오프 확정\"}"))
                .andExpect(jsonPath("$.memo").value("킥오프 확정"))
                .andExpect(jsonPath("$.log", hasSize(3)));

        mvc.perform(get("/api/history")).andExpect(jsonPath("$.entries", hasSize(3)));

        mvc.perform(post("/api/history/undo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value("새벽상사 메모"));
        mvc.perform(get(location)).andExpect(jsonPath("$.st").value(4)).andExpect(jsonPath("$.memo").value(""));

        mvc.perform(post("/api/history/undo")).andExpect(jsonPath("$.label").value("새벽상사 단계 변경"));
        mvc.perform(post("/api/history/undo"))
                .andExpect(jsonPath("$.label").value("리드 추가"))
                .andExpect(jsonPath("$.canUndo").value(false))
                .andExpect(jsonPath("$.deals", hasSize(18)));
        mvc.perform(post("/api/history/undo")).andExpect(status().isConflict());
    }

    @Test
    void deleteThenUndoRestoresSameId() throws Exception {
        mvc.perform(delete("/api/deals/d3")).andExpect(status().isNoContent());
        mvc.perform(get("/api/deals/d3")).andExpect(status().isNotFound());
        mvc.perform(post("/api/history/undo")).andExpect(jsonPath("$.label").value("다온테크 삭제"));
        mvc.perform(get("/api/deals/d3")).andExpect(jsonPath("$.co").value("다온테크"));
    }

    @Test
    void validatesInput() throws Exception {
        mvc.perform(post("/api/deals").contentType(MediaType.APPLICATION_JSON).content("{\"co\":\"\",\"v\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isNotEmpty());
        mvc.perform(patch("/api/deals/d1/stage").contentType(MediaType.APPLICATION_JSON).content("{\"st\":9}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void computesKpisAndInsights() throws Exception {
        mvc.perform(get("/api/kpis"))
                .andExpect(jsonPath("$.openCount").value(16))
                .andExpect(jsonPath("$.wonCount").value(2))
                .andExpect(jsonPath("$.wonAmount").value(215))
                .andExpect(jsonPath("$.riskCount").value(4))
                .andExpect(jsonPath("$.followUpCount").value(4));
        mvc.perform(get("/api/deals/d4/insights"))
                .andExpect(jsonPath("$.signals[0].tone").value("bad"))
                .andExpect(jsonPath("$.signals[0].text").value("18일 동안 연락 없음"))
                .andExpect(jsonPath("$.nextAction").value("윤채원 사업개발 매니저님께 근황 확인 연락"));
        mvc.perform(get("/api/meta"))
                .andExpect(jsonPath("$.stages", hasSize(5)))
                .andExpect(jsonPath("$.wonStage").value(4))
                .andExpect(jsonPath("$.followUpDays").value(15))
                .andExpect(jsonPath("$.owners", hasSize(4)));
    }

    @Test
    void listsFollowUpsByDaysWithoutContactDesc() throws Exception {
        mvc.perform(get("/api/deals/follow-ups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thresholdDays").value(15))
                .andExpect(jsonPath("$.count").value(4))
                .andExpect(jsonPath("$.deals[0].co").value("초록농산"))
                .andExpect(jsonPath("$.deals[0].last").value(27))
                .andExpect(jsonPath("$.deals[1].co").value("세움건설"))
                .andExpect(jsonPath("$.deals[2].co").value("푸른에너지"))
                .andExpect(jsonPath("$.deals[3].co").value("솔빛화학"))
                .andExpect(jsonPath("$.deals[3].last").value(15));
    }

    @Test
    void markContactedResetsDaysKeepsMemoAndCanBeUndone() throws Exception {
        mvc.perform(post("/api/deals/d12/contacted"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.last").value(0))
                .andExpect(jsonPath("$.memo").value("첫 연락 후 무응답"))
                .andExpect(jsonPath("$.log[1].t").value("재연락 완료"));
        mvc.perform(get("/api/deals/follow-ups")).andExpect(jsonPath("$.count").value(3));
        mvc.perform(get("/api/kpis")).andExpect(jsonPath("$.followUpCount").value(3));

        mvc.perform(post("/api/history/undo")).andExpect(jsonPath("$.label").value("초록농산 재연락"));
        mvc.perform(get("/api/deals/d12")).andExpect(jsonPath("$.last").value(27));
        mvc.perform(get("/api/deals/follow-ups")).andExpect(jsonPath("$.count").value(4));
    }

    @Test
    void movingStageCountsAsContactAndUnknownDealIs404() throws Exception {
        mvc.perform(patch("/api/deals/d12/stage").contentType(MediaType.APPLICATION_JSON).content("{\"st\":4}"));
        mvc.perform(get("/api/deals/follow-ups")).andExpect(jsonPath("$.count").value(3));
        mvc.perform(post("/api/deals/nope/contacted")).andExpect(status().isNotFound());
    }
}
