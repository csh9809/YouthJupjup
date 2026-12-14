package com.youthjupjup.backend.common.eligibility;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class VerdictCalculatorTest {

    @Test
    @DisplayName("미충족이 하나라도 있으면 불가")
    void ineligibleWhenAnyNotMet() {
        // given: 확인 필요가 섞여 있어도 미충족이 우선해야 한다
        List<ConditionResult> conditions = List.of(
                condition(ConditionStatus.MET),
                condition(ConditionStatus.NEEDS_CHECK),
                condition(ConditionStatus.NOT_MET)
        );

        // when
        Verdict result = VerdictCalculator.calculate(conditions);

        // then
        assertThat(result).isEqualTo(Verdict.INELIGIBLE);
    }

    @Test
    @DisplayName("미충족 없이 확인 필요가 있으면 조건부")
    void conditionalWhenNeedsCheckWithoutNotMet() {
        // given
        List<ConditionResult> conditions = List.of(
                condition(ConditionStatus.MET),
                condition(ConditionStatus.NEEDS_CHECK)
        );

        // when
        Verdict result = VerdictCalculator.calculate(conditions);

        // then
        assertThat(result).isEqualTo(Verdict.CONDITIONAL);
    }

    @Test
    @DisplayName("모두 충족이면 신청 가능")
    void eligibleWhenAllMet() {
        // given
        List<ConditionResult> conditions = List.of(
                condition(ConditionStatus.MET),
                condition(ConditionStatus.MET)
        );

        // when
        Verdict result = VerdictCalculator.calculate(conditions);

        // then
        assertThat(result).isEqualTo(Verdict.ELIGIBLE);
    }

    @Test
    @DisplayName("조건이 없으면 신청 가능 (임시: #1 회의에서 결정)")
    void eligibleWhenEmpty() {
        // given
        List<ConditionResult> conditions = List.of();

        // when
        Verdict result = VerdictCalculator.calculate(conditions);

        // then
        assertThat(result).isEqualTo(Verdict.ELIGIBLE);
    }

    private ConditionResult condition(ConditionStatus status) {
        return new ConditionResult("AGE", "테스트 조건", status, null, null, null);
    }
}
