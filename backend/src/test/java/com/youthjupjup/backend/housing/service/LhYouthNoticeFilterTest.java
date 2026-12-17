package com.youthjupjup.backend.housing.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class LhYouthNoticeFilterTest {

    @ParameterizedTest(name = "[{index}] {0} + {1} → {2} ({3})")
    @CsvSource({
            "06, 063,  true,  행복주택",
            "13, 131,  true,  청년매입임대",
            "13, 1315, true,  청년매입임대(수시)",
            "13, 134,  true,  기숙사형매입임대",
            "13, 130,  true,  청년신혼부부매입임대리츠",
            "13, 137,  true,  청년전세임대",
            "39, 063,  false, 신혼희망타운 행복주택",
            "06, 064,  false, 가정어린이집",
            "06, 062,  false, 국민·영구임대",
            "13, 132,  false, 신혼부부 매입임대",
            "13, 144,  false, 공공전세",
            "01, 063,  false, 토지 공고",
    })
    void isYouthNotice(String uppAisTpCd, String splInfTpCd, boolean expected, String description) {
        assertThat(LhYouthNoticeFilter.isYouthNotice(uppAisTpCd, splInfTpCd)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "[{index}] 공고유형={0}, 공급유형={1} → false")
    @CsvSource({
            ", 063",
            "06, ",
            ", ",
    })
    void notYouthWhenCodeMissing(String uppAisTpCd, String splInfTpCd) {
        assertThat(LhYouthNoticeFilter.isYouthNotice(uppAisTpCd, splInfTpCd)).isFalse();
    }
}
