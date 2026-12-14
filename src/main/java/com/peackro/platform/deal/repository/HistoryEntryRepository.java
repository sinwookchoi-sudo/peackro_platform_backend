package com.peackro.platform.deal.repository;

import com.peackro.platform.deal.domain.HistoryEntry;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoryEntryRepository extends JpaRepository<HistoryEntry, Long> {

    Optional<HistoryEntry> findTopByOrderByIdDesc();

    List<HistoryEntry> findAllByOrderByIdDesc();
}
