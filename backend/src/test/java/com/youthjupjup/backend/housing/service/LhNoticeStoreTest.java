package com.youthjupjup.backend.housing.service;

import com.youthjupjup.backend.housing.entity.LhNotice;
import com.youthjupjup.backend.housing.entity.LhNoticeRaw;
import com.youthjupjup.backend.housing.repository.LhNoticeRawRepository;
import com.youthjupjup.backend.housing.repository.LhNoticeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// LhNoticeStore.saveList()의 "상세를 다시 받을 공고" 판단을 API·DB 없이 확인한다
class LhNoticeStoreTest {

    private static final String PAN_ID = "2015122300021185";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private LhNoticeRepository noticeRepository;
    private LhNoticeRawRepository rawRepository;
    private LhNoticeStore store;

    private LhNotice notice;   // DB에 이미 있는 공고 (공고중, 12/30 마감)
    private LhNoticeRaw raw;   // 그 공고의 원본 (상세·공급정보 저장된 상태)

    @BeforeEach
    void setUp() {
        noticeRepository = mock(LhNoticeRepository.class);
        rawRepository = mock(LhNoticeRawRepository.class);
        store = new LhNoticeStore(noticeRepository, rawRepository);

        notice = LhNotice.builder()
                .panId(PAN_ID).panNm("원주태장8 행복주택 예비입주자 모집")
                .uppAisTpCd("06").aisTpCd("10").splInfTpCd("063").ccrCnntSysDsCd("03")
                .panSs("공고중").clsgDt(LocalDate.of(2026, 12, 30))
                .build();
        raw = new LhNoticeRaw(PAN_ID, "{}");
        raw.updateDetail("[\"상세\"]", "[\"공급\"]");

        when(noticeRepository.findAllById(anyIterable())).thenReturn(List.of(notice));
        when(rawRepository.findAllById(anyIterable())).thenReturn(List.of(raw));
    }

    @Test
    void 상태가_바뀌면_상세를_비우고_수집_대상에_넣는다() {
        List<LhNotice> needDetail = store.saveList(List.of(listItem("접수중", "2026.12.30")));

        assertThat(needDetail).containsExactly(notice);
        assertThat(notice.getPanSs()).isEqualTo("접수중");
        assertThat(raw.getDetailPayload()).isNull();
        assertThat(raw.getSupplyPayload()).isNull();
    }

    @Test
    void 마감일이_바뀌어도_상세를_비우고_수집_대상에_넣는다() {
        List<LhNotice> needDetail = store.saveList(List.of(listItem("공고중", "2027.01.15")));

        assertThat(needDetail).containsExactly(notice);
        assertThat(notice.getClsgDt()).isEqualTo(LocalDate.of(2027, 1, 15));
        assertThat(raw.getDetailPayload()).isNull();
    }

    @Test
    void 상태_변경_당일_상세_수집이_실패해도_다음_날_다시_수집_대상이_된다() {
        // 1일차: 상태 변경 감지. 상세 수집은 실패했다고 보고 saveDetail()을 부르지 않는다
        store.saveList(List.of(listItem("접수중", "2026.12.30")));

        // 2일차: 상태는 그대로지만 상세가 비어 있으므로 다시 대상이 된다
        List<LhNotice> nextDay = store.saveList(List.of(listItem("접수중", "2026.12.30")));

        assertThat(nextDay).containsExactly(notice);
    }

    @Test
    void 아무것도_안_바뀌고_상세가_있으면_수집_대상이_아니다() {
        List<LhNotice> needDetail = store.saveList(List.of(listItem("공고중", "2026.12.30")));

        assertThat(needDetail).isEmpty();
        assertThat(raw.getDetailPayload()).isEqualTo("[\"상세\"]");
    }

    @Test
    void 필수값이_빠진_공고는_건너뛰고_나머지는_처리한다() {
        JsonNode noName = MAPPER.readTree("""
                {"PAN_ID": "2026121700000001", "PAN_NM": "", "UPP_AIS_TP_CD": "06",
                 "SPL_INF_TP_CD": "063", "CCR_CNNT_SYS_DS_CD": "03"}
                """);

        List<LhNotice> needDetail = store.saveList(List.of(noName, listItem("접수중", "2026.12.30")));

        assertThat(needDetail).containsExactly(notice);                 // 정상 공고는 처리됨
        verify(noticeRepository, never()).save(any());                  // 이름 없는 공고는 저장하지 않음
        verify(rawRepository, never()).save(any());
    }

    private JsonNode listItem(String panSs, String clsgDt) {
        return MAPPER.readTree("""
                {"PAN_ID": "%s", "PAN_NM": "원주태장8 행복주택 예비입주자 모집",
                 "UPP_AIS_TP_CD": "06", "AIS_TP_CD": "10", "SPL_INF_TP_CD": "063",
                 "CCR_CNNT_SYS_DS_CD": "03", "PAN_SS": "%s", "CLSG_DT": "%s",
                 "PAN_NT_ST_DT": "2026.12.15", "CNP_CD_NM": "강원특별자치도"}
                """.formatted(PAN_ID, panSs, clsgDt));
    }
}
