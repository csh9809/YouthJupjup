package com.youthjupjup.backend.housing.service;

import com.youthjupjup.backend.housing.client.LhDetailRequest;
import com.youthjupjup.backend.housing.client.LhNoticeClient;
import com.youthjupjup.backend.housing.entity.LhNotice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class LhNoticeSyncService {

    private static final int PAGE_SIZE = 100;
    private static final int SYNC_MONTHS = 2;

    private final LhNoticeClient client;
    private final LhNoticeStore store;

    // 최근 2개월 공고 목록을 페이지 끝까지 모두 받음
    List<JsonNode> fetchAllNotices(LocalDate today) {
        LocalDate from = today.minusMonths(SYNC_MONTHS);
        List<JsonNode> notices = new ArrayList<>();
        for (String uppAisTpCd : LhYouthNoticeFilter.UPPER_TYPES) {
            notices.addAll(fetchAllPages(uppAisTpCd, from, today));
        }
        return notices;
    }

    private List<JsonNode> fetchAllPages(String uppAisTpCd, LocalDate from, LocalDate to) {
        List<JsonNode> result = new ArrayList<>();
        int page = 1;

        while (true) {
            JsonNode response = client.fetchNoticePage(uppAisTpCd, from, to, page, PAGE_SIZE);
            JsonNode rows = response.path(1).path("dsList");

            if (rows.isEmpty()) {                       // 멈춤 조건 1: 빈 목록
                break;
            }
            rows.forEach(result::add);

            int total = rows.path(0).path("ALL_CNT").asInt();
            if (page * PAGE_SIZE >= total) {            // 멈춤 조건 2: 마지막 페이지
                break;
            }
            page++;
        }

        log.info("LH 공고 목록 수집: 유형 {} {}건", uppAisTpCd, result.size());
        return result;
    }

    List<JsonNode> fetchYouthNotices(LocalDate today) {
        return fetchAllNotices(today).stream()
                .filter(notice -> LhYouthNoticeFilter.isYouthNotice(
                        notice.path("UPP_AIS_TP_CD").asString(),
                        notice.path("SPL_INF_TP_CD").asString()))
                .toList();
    }

    public void sync(LocalDate today) {
        List<JsonNode> youthNotices = fetchYouthNotices(today);
        List<LhNotice> needDetail = store.saveList(youthNotices);

        int failed = 0;
        for (LhNotice notice : needDetail) {
            if (!fetchAndSaveDetail(notice)) {
                failed++;
            }
        }
        log.info("LH 상세·공급정보 수집: 대상 {}건, 실패 {}건", needDetail.size(), failed);
    }

    // 공고 한 건의 상세·공급정보를 받아 저장한다. 실패하면 건너뛰고 false (다음 수집 때 다시 시도)
    private boolean fetchAndSaveDetail(LhNotice notice) {
        LhDetailRequest request = new LhDetailRequest(
                notice.getPanId(),
                notice.getSplInfTpCd(),
                notice.getCcrCnntSysDsCd(),
                notice.getUppAisTpCd(),
                notice.getAisTpCd());
        try {
            JsonNode detail = client.fetchDetail(request);
            JsonNode supply = client.fetchSupply(request);
            if (!isSuccess(detail) || !isSuccess(supply)) {
                log.warn("LH 상세·공급정보 응답 오류: {}", notice.getPanId());
                return false;
            }
            store.saveDetail(notice.getPanId(), detail.toString(), supply.toString());
            return true;
        } catch (RestClientException e) {
            // 메시지에는 인증키가 든 URL이 들어갈 수 있어서 예외 종류만 남긴다
            log.warn("LH 상세·공급정보 호출 실패: {} ({})", notice.getPanId(), e.getClass().getSimpleName());
            return false;
        }
    }

    // 배열 응답이고, resHeader가 있으면 SS_CODE가 Y여야 성공
    private boolean isSuccess(JsonNode response) {
        if (response == null || !response.isArray()) {
            return false;
        }
        JsonNode header = response.path(1).path("resHeader").path(0);
        return header.isMissingNode() || "Y".equals(header.path("SS_CODE").asString());
    }

}
