package com.youthjupjup.backend.housing.service;

import com.youthjupjup.backend.housing.client.LhNoticeClient;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// LhNoticeSyncService의 응답 판단(isSuccess)과 목록 페이지 수집을 API 없이 확인한다
class LhNoticeSyncServiceTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);

    // ---------- isSuccess ----------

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

    // ---------- 목록 페이지 수집 (가짜 클라이언트) ----------
    // closingFrom이 null이면 ① 최근 게시 조회, TODAY면 ② 미마감 조회다

    @Test
    void ALL_CNT가_없어도_덜_찬_페이지까지_모두_받는다() {
        LhNoticeClient client = mock(LhNoticeClient.class);
        when(client.fetchNoticePage(any(), any(), any(), isNull(), eq(1), anyInt())).thenReturn(page(0, 100, null));
        when(client.fetchNoticePage(any(), any(), any(), isNull(), eq(2), anyInt())).thenReturn(page(100, 100, null));
        when(client.fetchNoticePage(any(), any(), any(), isNull(), eq(3), anyInt())).thenReturn(page(200, 37, null));
        when(client.fetchNoticePage(any(), any(), any(), eq(TODAY), anyInt(), anyInt())).thenReturn(page(0, 0, null));

        List<JsonNode> notices = new LhNoticeSyncService(client, null).fetchAllNotices(TODAY);

        // 가짜 응답은 유형 06·13에 같은 PAN_ID를 주므로 중복 제거 후 237건
        assertThat(notices).hasSize(237);
        verify(client, times(2)).fetchNoticePage(any(), any(), any(), isNull(), eq(3), anyInt());   // 유형마다 3페이지까지
        verify(client, never()).fetchNoticePage(any(), any(), any(), isNull(), eq(4), anyInt());
    }

    @Test
    void ALL_CNT가_있으면_딱_맞게_끝날_때_빈_페이지를_더_부르지_않는다() {
        LhNoticeClient client = mock(LhNoticeClient.class);
        when(client.fetchNoticePage(any(), any(), any(), isNull(), eq(1), anyInt())).thenReturn(page(0, 100, 200));
        when(client.fetchNoticePage(any(), any(), any(), isNull(), eq(2), anyInt())).thenReturn(page(100, 100, 200));
        when(client.fetchNoticePage(any(), any(), any(), eq(TODAY), anyInt(), anyInt())).thenReturn(page(0, 0, null));

        List<JsonNode> notices = new LhNoticeSyncService(client, null).fetchAllNotices(TODAY);

        assertThat(notices).hasSize(200);
        verify(client, never()).fetchNoticePage(any(), any(), any(), isNull(), eq(3), anyInt());
    }

    @Test
    void PAGE를_무시하고_매번_꽉_찬_페이지가_와도_최대_페이지에서_멈춘다() {
        LhNoticeClient client = mock(LhNoticeClient.class);
        when(client.fetchNoticePage(any(), any(), any(), isNull(), anyInt(), anyInt())).thenReturn(page(0, 100, null));
        when(client.fetchNoticePage(any(), any(), any(), eq(TODAY), anyInt(), anyInt())).thenReturn(page(0, 0, null));

        new LhNoticeSyncService(client, null).fetchAllNotices(TODAY);

        // 유형 2개 × 최대 50페이지
        verify(client, times(100)).fetchNoticePage(any(), any(), any(), isNull(), anyInt(), anyInt());
    }

    @Test
    void 목록_응답_본문이_비면_어디서_났는지_알려주는_예외를_던진다() {
        LhNoticeClient client = mock(LhNoticeClient.class);
        when(client.fetchNoticePage(any(), any(), any(), any(), anyInt(), anyInt())).thenReturn(null);

        assertThatThrownBy(() -> new LhNoticeSyncService(client, null).fetchAllNotices(TODAY))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("유형 06")
                .hasMessageContaining("1페이지");
    }

    // PAN_ID가 start부터 이어지는 공고 size건짜리 목록 응답. allCnt가 null이면 ALL_CNT를 넣지 않는다
    private JsonNode page(int start, int size, Integer allCnt) {
        String rows = IntStream.range(start, start + size)
                .mapToObj(i -> allCnt == null
                        ? "{\"PAN_ID\": \"%d\"}".formatted(i)
                        : "{\"PAN_ID\": \"%d\", \"ALL_CNT\": \"%d\"}".formatted(i, allCnt))
                .collect(Collectors.joining(","));
        return json("[{\"dsSch\": [{}]}, {\"dsList\": [" + rows + "]}]");
    }

    private JsonNode json(String text) {
        return MAPPER.readTree(text);
    }
}
