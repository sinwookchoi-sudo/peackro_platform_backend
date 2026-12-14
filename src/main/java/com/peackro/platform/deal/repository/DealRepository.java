package com.peackro.platform.deal.repository;

import com.peackro.platform.deal.domain.Deal;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DealRepository extends JpaRepository<Deal, String> {

    @EntityGraph(attributePaths = "logs")
    @Query("select distinct d from Deal d")
    List<Deal> findAllWithLogs();
}
