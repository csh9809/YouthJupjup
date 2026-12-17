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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class LhNoticeSyncService {

    private static final int PAGE_SIZE = 100;
    private static final int MAX_PAGES = 50;             // 유형·조회당 최대 5,000건 (실측 최대 1,089건)
    private static final int SYNC_MONTHS = 2;            // ① 최근 게시 공고를 볼 기간
    private static final int OPEN_LOOKBACK_MONTHS = 12;  // ② 아직 마감 안 된 공고를 찾을 게시일 범위 (연 단위 수시 모집 포함)

    private final LhNoticeClient client;
    private final LhNoticeStore store;

    // ① 최근 2개월 게시 공고 + ② 12개월 안에 게시됐지만 아직 마감 안 된 공고. PAN_ID로 중복 제거
    // ①만 보면 오래전에 올라온 수시 모집(예: 청년전세임대)이 빠지고, ②만 보면 마감 직후의 마지막 상태를 못 받는다
    List<JsonNode> fetchAllNotices(LocalDate today) {
        Map<String, JsonNode> byPanId = new LinkedHashMap<>();
        for (String uppAisTpCd : LhYouthNoticeFilter.UPPER_TYPES) {
            List<JsonNode> recent = fetchAllPages(uppAisTpCd, today.minusMonths(SYNC_MONTHS), today, null);
            List<JsonNode> open = fetchAllPages(uppAisTpCd, today.minusMonths(OPEN_LOOKBACK_MONTHS), today, today);
            for (JsonNode notice : recent) {
                byPanId.putIfAbsent(notice.path("PAN_ID").asString(), notice);
            }
            for (JsonNode notice : open) {
                byPanId.putIfAbsent(notice.path("PAN_ID").asString(), notice);
            }
        }
        return new ArrayList<>(byPanId.values());
    }

    private List<JsonNode> fetchAllPages(String uppAisTpCd, LocalDate from, LocalDate to, LocalDate closingFrom) {
        List<JsonNode> result = new ArrayList<>();
        int page = 1;

        while (true) {
            JsonNode response = client.fetchNoticePage(uppAisTpCd, from, to, closingFrom, page, PAGE_SIZE);
            if (response == null) {                     // 본문이 비면 "공고 없음"이 아니라 장애로 처리
                throw new IllegalStateException(
                        "LH 목록 응답 본문이 비어 있음 (유형 " + uppAisTpCd + ", " + page + "페이지)");
            }
            JsonNode rows = response.path(1).path("dsList");

            if (rows.isEmpty()) {                       // 멈춤 조건 1: 빈 목록
                break;
            }
            rows.forEach(result::add);

            if (rows.size() < PAGE_SIZE) {              // 멈춤 조건 2: 덜 찬 페이지 = 마지막 (ALL_CNT가 없어도 동작)
                break;
            }
            int total = rows.path(0).path("ALL_CNT").asInt(0);
            if (total > 0 && page * PAGE_SIZE >= total) {   // 멈춤 조건 3: 전체 건수에 도달 (ALL_CNT가 있을 때만)
                break;
            }
            if (page >= MAX_PAGES) {                    // 안전장치: API가 PAGE를 무시해도 무한 반복하지 않게
                log.warn("LH 공고 목록 수집: 유형 {} 최대 {}페이지에서 중단", uppAisTpCd, MAX_PAGES);
                break;
            }
            page++;
        }

        log.info("LH 공고 목록 수집: 유형 {} {} {}건", uppAisTpCd,
                closingFrom == null ? "최근 게시" : "미마감", result.size());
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

    // 배열 응답이고, 두 번째 객체(실제 데이터)가 있고, resHeader가 있으면 SS_CODE가 Y여야 성공
    // 필드를 쓰지 않는 판단이라 static, 단위 테스트에서 부를 수 있게 package-private
    static boolean isSuccess(JsonNode response) {
        if (response == null || !response.isArray()) {
            return false;
        }
        JsonNode body = response.path(1);
        if (!body.isObject()) {
            return false;
        }
        JsonNode header = body.path("resHeader").path(0);
        return header.isMissingNode() || "Y".equals(header.path("SS_CODE").asString());
    }

}
