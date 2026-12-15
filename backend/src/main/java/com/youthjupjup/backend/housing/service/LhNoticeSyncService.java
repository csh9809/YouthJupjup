package com.youthjupjup.backend.housing.service;

import com.youthjupjup.backend.housing.client.LhNoticeClient;
import com.youthjupjup.backend.housing.entity.LhNotice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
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

    // 수집 전체 흐름의 입구. 러너나 스케줄러가 이 메서드를 부른다
    public void sync(LocalDate today) {
        List<JsonNode> youthNotices = fetchYouthNotices(today);
        List<LhNotice> needDetail = store.saveList(youthNotices);
        // 4단계: needDetail 공고의 상세·공급정보 수집
    }

}
