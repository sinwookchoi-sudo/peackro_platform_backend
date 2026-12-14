package com.peackro.platform.deal.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peackro.platform.common.ConflictException;
import com.peackro.platform.config.AppProperties;
import com.peackro.platform.deal.domain.Deal;
import com.peackro.platform.deal.domain.HistoryEntry;
import com.peackro.platform.deal.dto.HistoryResponse;
import com.peackro.platform.deal.repository.DealRepository;
import com.peackro.platform.deal.repository.HistoryEntryRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 되돌리기 기록. 변경 직전의 전체 딜 목록을 스냅샷으로 남기고, undo 시 그대로 복원한다.
 * 프론트엔드 useDeals 의 history 스택(최대 30개)을 서버로 옮긴 것이다.
 */
@Service
@Transactional
public class HistoryService {

    private final HistoryEntryRepository historyRepository;
    private final DealRepository dealRepository;
    private final ObjectMapper objectMapper;
    private final AppProperties props;
    private final Clock clock;

    public HistoryService(HistoryEntryRepository historyRepository, DealRepository dealRepository,
                          ObjectMapper objectMapper, AppProperties props, Clock clock) {
        this.historyRepository = historyRepository;
        this.dealRepository = dealRepository;
        this.objectMapper = objectMapper;
        this.props = props;
        this.clock = clock;
    }

    /** 현재 상태를 label 과 함께 기록한다. 변경을 적용하기 직전에 호출해야 한다. */
    public void record(String label) {
        List<DealSnapshot> snapshot = dealRepository.findAllWithLogs().stream().map(DealSnapshot::of).toList();
        historyRepository.save(new HistoryEntry(label, write(snapshot), clock.instant()));
        trim();
    }

    /** 가장 최근 기록으로 전체 딜 목록을 복원하고, 그 기록의 label 을 돌려준다. */
    public String undo() {
        HistoryEntry last = historyRepository.findTopByOrderByIdDesc()
                .orElseThrow(() -> new ConflictException("되돌릴 변경 내역이 없습니다."));
        List<Deal> restored = read(last.getSnapshot()).stream().map(DealSnapshot::toEntity).toList();
        dealRepository.deleteAll();
        dealRepository.flush();
        dealRepository.saveAll(restored);
        historyRepository.delete(last);
        return last.getLabel();
    }

    @Transactional(readOnly = true)
    public HistoryResponse list() {
        var entries = historyRepository.findAllByOrderByIdDesc().stream()
                .map(h -> new HistoryResponse.Entry(h.getId(), h.getLabel(), h.getCreatedAt()))
                .toList();
        return new HistoryResponse(!entries.isEmpty(), entries);
    }

    @Transactional(readOnly = true)
    public boolean canUndo() {
        return historyRepository.count() > 0;
    }

    public void clear() {
        historyRepository.deleteAllInBatch();
    }

    private void trim() {
        List<HistoryEntry> all = historyRepository.findAllByOrderByIdDesc();
        if (all.size() > props.historyLimit()) {
            historyRepository.deleteAll(all.subList(props.historyLimit(), all.size()));
        }
    }

    private String write(List<DealSnapshot> snapshot) {
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("스냅샷 직렬화 실패", e);
        }
    }

    private List<DealSnapshot> read(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("스냅샷 역직렬화 실패", e);
        }
    }
}
