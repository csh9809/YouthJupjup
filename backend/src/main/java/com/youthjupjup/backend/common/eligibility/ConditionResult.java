package com.youthjupjup.backend.common.eligibility;

public record ConditionResult(
        String type,
        String description,
        ConditionStatus status,
        String quote,
        QuoteSource quoteSource,
        String question
) {
}
