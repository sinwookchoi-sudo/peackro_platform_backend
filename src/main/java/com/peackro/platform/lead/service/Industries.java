package com.peackro.platform.lead.service;

/** 한국표준산업분류(KSIC) 코드를 딜 화면에서 쓰는 업종 이름으로 바꾼다. */
final class Industries {

    private Industries() {}

    static String fromKsic(String code) {
        if (code == null || code.length() < 2 || !code.chars().allMatch(Character::isDigit)) return "기타";
        if (code.startsWith("582")) return "IT 서비스"; // 소프트웨어 개발·공급
        if (code.startsWith("21")) return "제약";
        int d = Integer.parseInt(code.substring(0, 2));
        if (d <= 3) return "농업";
        if (d <= 8) return "광업";
        if (d <= 12) return "식품";
        if (d <= 34) return "제조";
        if (d == 35) return "에너지";
        if (d <= 39) return "환경";
        if (d <= 42) return "건설";
        if (d <= 47) return "유통";
        if (d <= 52) return "물류";
        if (d <= 56) return "숙박";
        if (d <= 60) return "미디어";
        if (d <= 63) return "IT 서비스";
        if (d <= 66) return "금융";
        if (d == 68) return "부동산";
        if (d <= 73) return "전문 서비스";
        if (d <= 76) return "사업 지원";
        if (d == 85) return "교육";
        if (d <= 87 && d >= 86) return "헬스케어";
        if (d <= 91 && d >= 90) return "문화·여가";
        return "기타";
    }
}
