package com.peackro.platform.trading;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** 실제 SQLite 파일(Chinook 처럼 다른 테이블도 있는 DB)에 trading_volume_up 을 만들어 확인한다. */
@SpringBootTest
@AutoConfigureMockMvc
class TradingApiTest {

    static final Path DB = createDb();

    static Path createDb() {
        try {
            Path file = Files.createTempFile("trading-test", ".db");
            file.toFile().deleteOnExit();
            try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + file); Statement s = c.createStatement()) {
                s.execute("CREATE TABLE Artist (ArtistId INTEGER PRIMARY KEY, Name NVARCHAR(120))"); // Chinook 테이블
                s.execute("""
                        CREATE TABLE trading_volume_up (
                          id INTEGER PRIMARY KEY AUTOINCREMENT,
                          trade_date TEXT NOT NULL,
                          stock_code TEXT NOT NULL,
                          corp_name TEXT NOT NULL,
                          volume INTEGER)""");
                String[][] rows = {
                        {"2026-12-01", "000001", "가람전자"},
                        {"2026-12-10", "000001", "가람전자"},
                        {"2026-12-20", "000001", "가람전자홀딩스"}, // 사명 변경: 최근 이름을 쓴다
                        {"2026-12-05", "000002", "나루바이오"},
                        {"2026-12-22", "000002", "나루바이오"},
                        {"2026-12-03", "000003", "다솜건설"},
                        {"2026-12-04", "000003", "다솜건설"},
                        {"2026-12-15", "000004", "라온식품"}}; // 1번만 등장: 제외
                for (String[] r : rows) {
                    s.execute("INSERT INTO trading_volume_up (trade_date, stock_code, corp_name, volume) VALUES ('"
                            + r[0] + "','" + r[1] + "','" + r[2] + "',1000)");
                }
            }
            return file;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void tradingDb(DynamicPropertyRegistry r) {
        r.add("app.trading.datasource.url", () -> "jdbc:sqlite:" + DB);
    }

    @Autowired MockMvc mvc;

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
    void listsActualColumns() throws Exception {
        mvc.perform(get("/api/trading/columns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].name").value("id"))
                .andExpect(jsonPath("$[0].primaryKey").value(true))
                .andExpect(jsonPath("$[1].name").value("trade_date"))
                .andExpect(jsonPath("$[1].type").value("TEXT"));
    }

    @Test
    void rejectsInvalidParameters() throws Exception {
        mvc.perform(get("/api/trading/active-companies").param("minCount", "1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/trading/active-companies").param("limit", "0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/trading/active-companies").param("from", "2026-12-10").param("to", "2026-12-01"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/trading/active-companies").param("from", "12/01")).andExpect(status().isBadRequest());
    }

    @Test
    void tradingDbIsReadOnly() throws Exception {
        long before = Files.size(DB);
        mvc.perform(get("/api/trading/active-companies")).andExpect(status().isOk());
        org.assertj.core.api.Assertions.assertThat(Files.size(DB)).isEqualTo(before);
    }

    /** 다른 컨텍스트: DB 파일이 없을 때 */
    @SpringBootTest(properties = "app.trading.datasource.url=jdbc:sqlite:/nonexistent/dir/Chinook.db")
    @AutoConfigureMockMvc
    @org.junit.jupiter.api.Nested
    @org.springframework.test.context.NestedTestConfiguration(
            org.springframework.test.context.NestedTestConfiguration.EnclosingConfiguration.OVERRIDE)
    class MissingDb {
        @Autowired MockMvc mvc;

        @Test
        void missingFileIs503WithPath() throws Exception {
            mvc.perform(get("/api/trading/active-companies"))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.message", containsString("/nonexistent/dir/Chinook.db")));
            // 읽기 전용이라 빈 DB 파일을 새로 만들지 않는다
            org.assertj.core.api.Assertions.assertThat(Path.of("/nonexistent/dir/Chinook.db")).doesNotExist();
        }
    }
}
