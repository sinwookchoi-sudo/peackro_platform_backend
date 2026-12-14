package com.peackro.platform.deal.dto;

import java.util.List;

/** 되돌리기 결과. 복원된 전체 딜 목록을 돌려준다. */
public record UndoResponse(String label, boolean canUndo, List<DealResponse> deals) {}
