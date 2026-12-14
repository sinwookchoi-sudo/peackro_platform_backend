package com.peackro.platform.lead.dart;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** OpenDART 공시검색(list.json) 결과 한 건. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DartDisclosure(
        @JsonProperty("corp_code") String corpCode,
        @JsonProperty("corp_name") String corpName,
        @JsonProperty("stock_code") String stockCode,
        /** Y=유가증권, K=코스닥, N=코넥스, E=기타 */
        @JsonProperty("corp_cls") String corpCls,
        @JsonProperty("report_nm") String reportName,
        @JsonProperty("rcept_no") String receiptNo,
        /** yyyyMMdd */
        @JsonProperty("rcept_dt") String receiptDate) {}
