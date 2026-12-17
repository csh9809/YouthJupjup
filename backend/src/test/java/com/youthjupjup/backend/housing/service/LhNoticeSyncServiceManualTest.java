package com.youthjupjup.backend.housing.service;

import com.youthjupjup.backend.housing.client.LhNoticeClient;
import com.youthjupjup.backend.housing.config.LhApiProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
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

        LocalDate today = LocalDate.now();
        List<JsonNode> notices = service.fetchAllNotices(today);

        Map<String, Long> countByUpper = notices.stream()
                .collect(Collectors.groupingBy(n -> n.path("UPP_AIS_TP_CD").asString(),
                        TreeMap::new, Collectors.counting()));
        long distinctPanIds = notices.stream()
                .map(n -> n.path("PAN_ID").asString()).distinct().count();
        List<JsonNode> olderButOpen = notices.stream()
                .filter(n -> postedDate(n).isBefore(today.minusMonths(2)))
                .toList();

        System.out.println("받은 건수(유형별): " + countByUpper);
        System.out.println("전체 " + notices.size() + "건, 서로 다른 PAN_ID " + distinctPanIds + "건");
        System.out.println("게시 2개월 초과인데 아직 마감 전이라 들어온 공고 " + olderButOpen.size() + "건");
        olderButOpen.forEach(n -> System.out.println("  " + n.path("SPL_INF_TP_CD").asString()
                + " | 게시 " + n.path("PAN_NT_ST_DT").asString() + " | 마감 " + n.path("CLSG_DT").asString()
                + " | " + n.path("PAN_NM").asString()));

        // 두 조회를 합쳐도 같은 공고는 한 번만 들어온다
        assertThat(distinctPanIds).isEqualTo(notices.size());
        // 최근 2개월 게시가 아닌 공고는 모두 아직 마감 전이어야 한다 (② 미마감 조회로 들어온 것)
        assertThat(olderButOpen).allSatisfy(n ->
                assertThat(closingDate(n)).isAfterOrEqualTo(today));
    }

    private static LocalDate postedDate(JsonNode notice) {
        return LocalDate.parse(notice.path("PAN_NT_ST_DT").asString(), DateTimeFormatter.ofPattern("yyyy.MM.dd"));
    }

    private static LocalDate closingDate(JsonNode notice) {
        return LocalDate.parse(notice.path("CLSG_DT").asString(), DateTimeFormatter.ofPattern("yyyy.MM.dd"));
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
