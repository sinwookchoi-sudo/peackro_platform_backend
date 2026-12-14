package com.peackro.platform.lead.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** app.dart.prefetch-cron 시각에 오늘의 추천 리드를 미리 만든다. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "app.dart", name = "prefetch-cron")
public class LeadRecommendationScheduler {

    private final LeadRecommendationService service;

    public LeadRecommendationScheduler(LeadRecommendationService service) {
        this.service = service;
    }

    @Scheduled(cron = "${app.dart.prefetch-cron}", zone = "${app.timezone:Asia/Seoul}")
    public void prefetch() {
        service.prefetch();
    }
}
