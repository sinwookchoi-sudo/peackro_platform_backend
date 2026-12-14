package com.peackro.platform.deal.domain;

import java.util.List;

/** 영업 단계 정의. 프론트엔드 STAGES 와 순서·확률이 같아야 한다. */
public final class Stages {

    public record Stage(String k, int p) {}

    public static final List<Stage> ALL = List.of(
            new Stage("리드", 10),
            new Stage("미팅", 25),
            new Stage("제안", 50),
            new Stage("협상", 75),
            new Stage("계약", 100));

    public static final int WON = ALL.size() - 1;

    /** 재연락 안내 기준: 진행 중이면서 이 일수 이상 무연락. */
    public static final int FOLLOW_UP_DAYS = 15;

    public static final List<String> OWNERS = List.of("김서연", "박준호", "이하늘", "최민재");

    private Stages() {}

    public static Stage of(int index) {
        validate(index);
        return ALL.get(index);
    }

    public static void validate(int index) {
        if (index < 0 || index > WON) {
            throw new IllegalArgumentException("단계 값은 0~" + WON + " 사이여야 합니다: " + index);
        }
    }
}
