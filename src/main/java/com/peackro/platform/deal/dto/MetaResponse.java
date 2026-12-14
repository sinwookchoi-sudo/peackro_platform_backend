package com.peackro.platform.deal.dto;

import com.peackro.platform.deal.domain.Stages;
import java.util.List;

/** 단계·영업 담당·업종 등 화면 구성용 기준 정보. */
public record MetaResponse(List<Stages.Stage> stages, int wonStage, int followUpDays, List<String> owners,
                           List<String> industries) {}
