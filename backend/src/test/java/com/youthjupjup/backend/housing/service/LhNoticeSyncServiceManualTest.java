package com.youthjupjup.backend.housing.service;

import com.youthjupjup.backend.housing.client.LhNoticeClient;
import com.youthjupjup.backend.housing.config.LhApiProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

// 실제 LH API를 호출하는 수동 확인용 테스트. 환경변수에 키가 있을 때만 실행된다.
@EnabledIfEnvironmentVariable(named = "LH_SERVICE_KEY", matches = ".+")
class LhNoticeSyncServiceManualTest {

    @Test
    void fetchAllNotices() {
        LhNoticeClient client = new LhNoticeClient(
                RestClient.builder(),
                new LhApiProperties(System.getenv("LH_SERVICE_KEY")));
        LhNoticeSyncService service = new LhNoticeSyncService(client, null); // 목록 수집만 확인하므로 저장소는 쓰지 않는다

        List<JsonNode> notices = service.fetchAllNotices(LocalDate.now());

        // 유형별 건수와 각 유형의 ALL_CNT를 비교한다
        Map<String, Long> countByUpper = notices.stream()
                .collect(Collectors.groupingBy(n -> n.path("UPP_AIS_TP_CD").asString(),
                        TreeMap::new, Collectors.counting()));
        Map<String, Integer> allCntByUpper = notices.stream()
                .collect(Collectors.toMap(n -> n.path("UPP_AIS_TP_CD").asString(),
                        n -> n.path("ALL_CNT").asInt(), (a, b) -> a, TreeMap::new));
        long distinctPanIds = notices.stream()
                .map(n -> n.path("PAN_ID").asString()).distinct().count();
        Map<String, Long> countBySupplyType = notices.stream()
                .collect(Collectors.groupingBy(
                        n -> n.path("SPL_INF_TP_CD").asString() + " " + n.path("AIS_TP_CD_NM").asString(),
                        TreeMap::new, Collectors.counting()));

        System.out.println("받은 건수(유형별): " + countByUpper);
        System.out.println("ALL_CNT(유형별): " + allCntByUpper);
        System.out.println("전체 " + notices.size() + "건, 서로 다른 PAN_ID " + distinctPanIds + "건");
        System.out.println("공급유형별: " + countBySupplyType);

        countByUpper.forEach((upper, count) ->
                assertThat(count).isEqualTo(allCntByUpper.get(upper).longValue()));
        assertThat(distinctPanIds).isEqualTo(notices.size());
    }

    @Test
    void fetchYouthNotices() {
        LhNoticeClient client = new LhNoticeClient(
                RestClient.builder(),
                new LhApiProperties(System.getenv("LH_SERVICE_KEY")));
        LhNoticeSyncService service = new LhNoticeSyncService(client, null); // 목록 수집만 확인하므로 저장소는 쓰지 않는다

        List<JsonNode> youth = service.fetchYouthNotices(LocalDate.now());

        Map<String, Long> countBySupplyType = youth.stream()
                .collect(Collectors.groupingBy(
                        n -> n.path("SPL_INF_TP_CD").asString() + " " + n.path("AIS_TP_CD_NM").asString(),
                        TreeMap::new, Collectors.counting()));
        System.out.println("청년 공고 " + youth.size() + "건: " + countBySupplyType);
        youth.stream().limit(5).forEach(n -> System.out.println(
                "  " + n.path("SPL_INF_TP_CD").asString() + " | " + n.path("PAN_NM").asString()));

        assertThat(youth).allSatisfy(n -> assertThat(n.path("SPL_INF_TP_CD").asString()).isNotEqualTo("064"));
    }
}
