package com.youthjupjup.backend.housing.client;

public record LhDetailRequest(
        String panId,
        String splInfTpCd,
        String ccrCnntSysDsCd,
        String uppAisTpCd,
        String aisTpCd      // 선택값, 없으면 null
) {
}
