package com.peackro.platform.lead.dart;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** OpenDART 기업개황(company.json). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DartCompany(
        @JsonProperty("status") String status,
        @JsonProperty("message") String message,
        @JsonProperty("corp_name") String corpName,
        @JsonProperty("ceo_nm") String ceoName,
        @JsonProperty("corp_cls") String corpCls,
        @JsonProperty("adres") String address,
        @JsonProperty("hm_url") String homepage,
        @JsonProperty("phn_no") String phone,
        /** 한국표준산업분류(KSIC) 코드 */
        @JsonProperty("induty_code") String industryCode) {}
