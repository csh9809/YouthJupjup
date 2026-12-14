package com.youthjupjup.backend.common.eligibility;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SourceType {
    POLICY("온통청년 정책"),
    LH_NOTICE("LH 주거 공고");

    private final String label;
}