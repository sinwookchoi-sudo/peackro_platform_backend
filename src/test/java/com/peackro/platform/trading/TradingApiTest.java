package com.peackro.platform.trading;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TradingApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        // 실제 테이블은 외부에서 관리한다. 테스트용으로 같은 컬럼만 만든다.
        jdbc.execute("DROP TABLE IF EXISTS trading_volume_up");
        jdbc.execute("""
                CREATE TABLE trading_volume_up (
                  id BIGINT AUTO_INCREMENT PRIMARY KEY,
                  trade_date DATE NOT NULL,
                  stock_code VARCHAR(6) NOT NULL,
                  corp_name VARCHAR(100) NOT NULL,
                  volume BIGINT)""");
        insert("2026-12-01", "000001", "가람전자");
        insert("2026-12-10", "000001", "가람전자");
        insert("2026-12-20", "000001", "가람전자홀딩스"); // 사명 변경: 최근 이름을 쓴다
        insert("2026-12-05", "000002", "나루바이오");
        insert("2026-12-22", "000002", "나루바이오");
        insert("2026-12-03", "000003", "다솜건설");
        insert("2026-12-04", "000003", "다솜건설");
        insert("2026-12-15", "000004", "라온식품");          // 1번만 등장: 제외
    }

    private void insert(String date, String code, String name) {
        jdbc.update("INSERT INTO trading_volume_up (trade_date, stock_code, corp_name, volume) VALUES (?, ?, ?, 1000)",
                java.sql.Date.valueOf(date), code, name);
    }

    @Test
    void companiesAppearingTwiceOrMoreByCountThenRecency() throws Exception {
        mvc.perform(get("/api/trading/active-companies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].stockCode").value("000001"))
                .andExpect(jsonPath("$[0].corpName").value("가람전자홀딩스"))
                .andExpect(jsonPath("$[0].appearCount").value(3))
                .andExpect(jsonPath("$[0].firstDate").value("2026-12-01"))
                .andExpect(jsonPath("$[0].lastDate").value("2026-12-20"))
                .andExpect(jsonPath("$[1].corpName").value("나루바이오"))   // 2번, 최근 12/22
                .andExpect(jsonPath("$[2].corpName").value("다솜건설"));    // 2번, 최근 12/04
    }

    @Test
    void filtersByDateRangeMinCountAndLimit() throws Exception {
        mvc.perform(get("/api/trading/active-companies").param("from", "2026-12-08"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].stockCode").value("000001"))
                .andExpect(jsonPath("$[0].appearCount").value(2));
        mvc.perform(get("/api/trading/active-companies").param("to", "2026-12-05"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].corpName").value("다솜건설"));
        mvc.perform(get("/api/trading/active-companies").param("minCount", "3"))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/trading/active-companies").param("limit", "2"))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void rejectsInvalidParameters() throws Exception {
        mvc.perform(get("/api/trading/active-companies").param("minCount", "1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/trading/active-companies").param("limit", "0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/trading/active-companies").param("from", "2026-12-10").param("to", "2026-12-01"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/trading/active-companies").param("from", "12/01")).andExpect(status().isBadRequest());
    }
}
