package com.peackro.platform.deal.service;

import com.peackro.platform.config.AppProperties;
import com.peackro.platform.deal.repository.DealRepository;
import java.time.Clock;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** DB가 비어 있으면 샘플 딜을 채운다 (app.seed-on-startup=true 일 때). */
@Component
public class SampleDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleDataSeeder.class);

    private final DealRepository dealRepository;
    private final AppProperties props;
    private final Clock clock;

    public SampleDataSeeder(DealRepository dealRepository, AppProperties props, Clock clock) {
        this.dealRepository = dealRepository;
        this.props = props;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!props.seedOnStartup() || dealRepository.count() > 0) return;
        var deals = SampleData.deals(LocalDate.now(clock));
        dealRepository.saveAll(deals);
        log.info("샘플 딜 {}건을 등록했습니다.", deals.size());
    }
}
