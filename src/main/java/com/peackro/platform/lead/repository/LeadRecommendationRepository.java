package com.peackro.platform.lead.repository;

import com.peackro.platform.lead.domain.LeadRecommendation;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LeadRecommendationRepository extends JpaRepository<LeadRecommendation, Long> {

    List<LeadRecommendation> findByRecommendDateOrderByIdAsc(LocalDate date);

    @Query("select r.corpCode from LeadRecommendation r")
    Set<String> findAllCorpCodes();
}
