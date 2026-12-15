package com.youthjupjup.backend.housing.service;

import java.util.List;
import java.util.Set;

// LH 공고가 청년 대상 임대 공고인지 코드로 판단한다. 공고명으로 추정하지 않는다.
public final class LhYouthNoticeFilter {

    // 공고유형: 06 임대주택, 13 주거복지 (39 신혼희망타운은 제외)
    public static final List<String> UPPER_TYPES = List.of("06", "13");

    // 공급유형: 063 행복주택, 130 청년신혼부부매입임대리츠, 131 청년매입임대,
    //          1315 청년매입임대(수시), 134 기숙사형매입임대, 137 청년전세임대 (064 가정어린이집은 제외)
    private static final Set<String> YOUTH_SUPPLY_TYPES =
            Set.of("063", "130", "131", "1315", "134", "137");

    private LhYouthNoticeFilter() {
    }

    public static boolean isYouthNotice(String uppAisTpCd, String splInfTpCd) {
        if (uppAisTpCd == null || splInfTpCd == null) {
            return false;
        }
        return UPPER_TYPES.contains(uppAisTpCd) && YOUTH_SUPPLY_TYPES.contains(splInfTpCd);
    }
}
