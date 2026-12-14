package com.peackro.platform.lead;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.peackro.platform.lead.dart.DartApiException;
import com.peackro.platform.lead.dart.DartProperties;
import com.peackro.platform.lead.dart.OpenDartClient;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** OpenDART 응답 형식(https://opendart.fss.or.kr/guide) 파싱 확인. */
class OpenDartClientTest {

    MockRestServiceServer server;
    OpenDartClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new OpenDartClient(new DartProperties("test-key", null, 5, 7, null), builder);
    }

    @Test
    void parsesDisclosureList() {
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://opendart.fss.or.kr/api/list.json")))
                .andExpect(queryParam("crtfc_key", "test-key"))
                .andExpect(queryParam("bgn_de", "20261207"))
                .andExpect(queryParam("end_de", "20261214"))
                .andExpect(queryParam("pblntf_ty", "I"))
                .andRespond(withSuccess("""
                        {"status":"000","message":"정상","page_no":1,"page_count":100,"total_count":1,"total_page":1,
                         "list":[{"corp_cls":"K","corp_name":"라온로보틱스","corp_code":"00000005","stock_code":"123456",
                                  "report_nm":"단일판매ㆍ공급계약체결","rcept_no":"20261212000005","flr_nm":"라온로보틱스",
                                  "rcept_dt":"20261212","rm":"코"}]}
                        """, MediaType.APPLICATION_JSON));
        var list = client.disclosures(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14), "I");
        assertThat(list).hasSize(1);
        assertThat(list.get(0).corpName()).isEqualTo("라온로보틱스");
        assertThat(list.get(0).corpCls()).isEqualTo("K");
        assertThat(list.get(0).receiptNo()).isEqualTo("20261212000005");
    }

    @Test
    void noDataIsEmptyAndErrorsThrow() {
        server.expect(requestTo(org.hamcrest.Matchers.containsString("list.json")))
                .andRespond(withSuccess("{\"status\":\"013\",\"message\":\"조회된 데이타가 없습니다.\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(org.hamcrest.Matchers.containsString("list.json")))
                .andRespond(withSuccess("{\"status\":\"010\",\"message\":\"등록되지 않은 키입니다.\"}", MediaType.APPLICATION_JSON));
        LocalDate d = LocalDate.of(2026, 12, 14);
        assertThat(client.disclosures(d, d, "B")).isEmpty();
        assertThatThrownBy(() -> client.disclosures(d, d, "B"))
                .isInstanceOf(DartApiException.class).hasMessageContaining("[010]");
    }

    @Test
    void parsesCompany() {
        server.expect(requestTo(org.hamcrest.Matchers.containsString("company.json")))
                .andExpect(queryParam("corp_code", "00126380"))
                .andRespond(withSuccess("""
                        {"status":"000","message":"정상","corp_code":"00126380","corp_name":"삼성전자(주)",
                         "corp_name_eng":"SAMSUNG ELECTRONICS CO,.LTD","stock_name":"삼성전자","stock_code":"005930",
                         "ceo_nm":"한종희, 경계현","corp_cls":"Y","jurir_no":"1301110006246","bizr_no":"1248100998",
                         "adres":"경기도 수원시 영통구  삼성로 129 (매탄동)","hm_url":"www.samsung.com/sec","ir_url":"",
                         "phn_no":"02-2255-0114","fax_no":"031-200-7538","induty_code":"264","est_dt":"19690113","acc_mt":"12"}
                        """, MediaType.APPLICATION_JSON));
        var c = client.company("00126380").orElseThrow();
        assertThat(c.ceoName()).isEqualTo("한종희, 경계현");
        assertThat(c.industryCode()).isEqualTo("264");
        assertThat(c.homepage()).isEqualTo("www.samsung.com/sec");
    }
}
