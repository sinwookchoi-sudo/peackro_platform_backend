package com.peackro.platform.deal.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 백만원 단위 금액을 읽기 쉬운 한국어 단위로 (프론트엔드 won() 과 동일). */
public final class Money {

    private Money() {}

    public static String won(long v) {
        if (v >= 10000) return trim(v / 10000.0) + "백억";
        if (v >= 100) return trim(v / 100.0) + "억";
        return v + "백만";
    }

    private static String trim(double n) {
        return BigDecimal.valueOf(n).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
