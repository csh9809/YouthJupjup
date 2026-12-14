package com.youthjupjup.backend.common.eligibility;

import java.util.List;

public final class VerdictCalculator {

    private VerdictCalculator() {}

    public static Verdict calculate(List<ConditionResult> conditions) {
        // 1. 미충족(NOT_MET)이 하나라도 있으면 → INELIGIBLE
        // 2. 확인 필요(NEEDS_CHECK)가 하나라도 있으면 → CONDITIONAL
        // 3. 나머지 → ELIGIBLE

        if (conditions.stream().anyMatch(c -> c.status() == ConditionStatus.NOT_MET)) {
            return Verdict.INELIGIBLE;
        }
        if (conditions.stream().anyMatch(c -> c.status() == ConditionStatus.NEEDS_CHECK)) {
            return Verdict.CONDITIONAL;
        }

        return Verdict.ELIGIBLE;
    }
}
