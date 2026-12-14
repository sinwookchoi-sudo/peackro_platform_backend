package com.peackro.platform.lead.dart;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** OpenDART REST API 클라이언트. https://opendart.fss.or.kr/guide/main.do */
@Component
public class OpenDartClient implements DartClient {

    private static final Logger log = LoggerFactory.getLogger(OpenDartClient.class);
    private static final DateTimeFormatter YMD = DateTimeFormatter.BASIC_ISO_DATE;
    private static final String OK = "000";
    private static final String NO_DATA = "013";
    private static final int PAGE_SIZE = 100;

    private final DartProperties props;
    private final RestClient rest;

    public OpenDartClient(DartProperties props, RestClient.Builder builder) {
        this.props = props;
        // 타임아웃은 spring.http.client.connect-timeout / read-timeout (application.yml)
        this.rest = builder.baseUrl(props.baseUrl()).build();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ListResponse(@JsonProperty("status") String status, @JsonProperty("message") String message,
                        @JsonProperty("list") List<DartDisclosure> list) {}

    @Override
    public boolean isConfigured() {
        return props.configured();
    }

    @Override
    public List<DartDisclosure> disclosures(LocalDate from, LocalDate to, String disclosureType) {
        ListResponse res = get(ListResponse.class, "/list.json", uri -> uri
                .queryParam("bgn_de", from.format(YMD))
                .queryParam("end_de", to.format(YMD))
                .queryParam("pblntf_ty", disclosureType)
                .queryParam("page_no", 1)
                .queryParam("page_count", PAGE_SIZE));
        if (res == null || NO_DATA.equals(res.status())) return List.of();
        check(res.status(), res.message());
        return res.list() == null ? List.of() : res.list();
    }

    @Override
    public Optional<DartCompany> company(String corpCode) {
        try {
            DartCompany c = get(DartCompany.class, "/company.json", uri -> uri.queryParam("corp_code", corpCode));
            if (c == null || !OK.equals(c.status())) return Optional.empty();
            return Optional.of(c);
        } catch (DartApiException e) {
            log.warn("DART 기업개황 조회 실패 corp_code={}: {}", corpCode, e.getMessage());
            return Optional.empty();
        }
    }

    private <T> T get(Class<T> type, String path,
                      java.util.function.Function<org.springframework.web.util.UriBuilder, org.springframework.web.util.UriBuilder> params) {
        if (!isConfigured()) throw new DartApiException("DART API 인증키(app.dart.api-key)가 설정되지 않았습니다.");
        try {
            return rest.get()
                    .uri(b -> params.apply(b.path(path).queryParam("crtfc_key", props.apiKey())).build())
                    .retrieve()
                    .body(type);
        } catch (RestClientException e) {
            throw new DartApiException("DART API 호출 실패: " + e.getMessage(), e);
        }
    }

    private static void check(String status, String message) {
        if (!OK.equals(status)) {
            throw new DartApiException("DART API 오류 [" + status + "] " + (message == null ? "" : message));
        }
    }
}
