package com.youthjupjup.backend.housing.service;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

// 상세·공급정보 응답을 저장해도 되는지 판단하는 isSuccess()를 API 없이 확인한다
class LhNoticeSyncServiceTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void 헤더가_Y이면_성공() {
        assertThat(LhNoticeSyncService.isSuccess(json("""
                [{"dsSch": [{}]}, {"resHeader": [{"SS_CODE": "Y"}], "dsSbd": [{"LGDN_ADR": "원주시"}]}]
                """))).isTrue();
    }

    @Test
    void 헤더가_Y가_아니면_실패() {
        assertThat(LhNoticeSyncService.isSuccess(json("""
                [{"dsSch": [{}]}, {"resHeader": [{"SS_CODE": "N"}]}]
                """))).isFalse();
    }

    @Test
    void 헤더가_없어도_데이터가_있으면_성공() {
        assertThat(LhNoticeSyncService.isSuccess(json("""
                [{"dsSch": [{}]}, {"dsList": [{"PAN_ID": "2015122300021185"}]}]
                """))).isTrue();
    }

    @Test
    void 두_번째_객체가_없으면_실패() {
        assertThat(LhNoticeSyncService.isSuccess(json("""
                [{"dsSch": [{}]}]
                """))).isFalse();
    }

    @Test
    void 두_번째_값이_객체가_아니면_실패() {
        assertThat(LhNoticeSyncService.isSuccess(json("""
                [{"dsSch": [{}]}, "error"]
                """))).isFalse();
    }

    @Test
    void 배열이_아니거나_null이면_실패() {
        assertThat(LhNoticeSyncService.isSuccess(json("""
                {"resHeader": [{"SS_CODE": "Y"}]}
                """))).isFalse();
        assertThat(LhNoticeSyncService.isSuccess(null)).isFalse();
    }

    private JsonNode json(String text) {
        return MAPPER.readTree(text);
    }
}
