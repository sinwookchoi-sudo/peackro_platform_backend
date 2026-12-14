package com.peackro.platform.deal.service;

import com.peackro.platform.deal.domain.Deal;
import java.time.LocalDate;
import java.util.List;

/** 되돌리기 스냅샷에 저장되는 딜 한 건. */
record DealSnapshot(String id, String company, String contactName, String contactTitle, String industry, long amount,
                    int stage, String owner, LocalDate lastContactDate, int health, String memo, List<Log> logs) {

    record Log(LocalDate date, String text) {}

    static DealSnapshot of(Deal d) {
        return new DealSnapshot(d.getId(), d.getCompany(), d.getContactName(), d.getContactTitle(), d.getIndustry(),
                d.getAmount(), d.getStage(), d.getOwner(), d.getLastContactDate(), d.getHealth(), d.getMemo(),
                d.getLogs().stream().map(l -> new Log(l.getDate(), l.getText())).toList());
    }

    Deal toEntity() {
        Deal d = new Deal(id, company, contactName, contactTitle, industry, amount, stage, owner, lastContactDate,
                health, memo);
        logs.forEach(l -> d.addLog(l.date(), l.text()));
        return d;
    }
}
