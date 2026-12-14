package com.youthjupjup.backend.common.eligibility;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum QuoteSource {
    POLICY_TEXT("정책 원문"),
    LH_ELIGIBILITY_TEXT("LH 신청자격 텍스트"),
    LH_NOTICE_PDF("LH 공고문 PDF");

    private final String label;
}
