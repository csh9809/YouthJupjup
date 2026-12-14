package com.youthjupjup.backend.common.eligibility;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Verdict {
    ELIGIBLE("신청 가능"),
    CONDITIONAL("조건부"),
    INELIGIBLE("불가");

    private final String label;
}
