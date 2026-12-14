package com.youthjupjup.backend.common.eligibility;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ConditionStatus {
    MET("충족"),
    NOT_MET("미충족"),
    NEEDS_CHECK("확인 필요");

    private final String label;
}
