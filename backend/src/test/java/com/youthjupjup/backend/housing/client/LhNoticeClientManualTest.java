package com.youthjupjup.backend.housing.client;

import com.youthjupjup.backend.housing.config.LhApiProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

// 실제 LH API를 호출하는 수동 확인용 테스트. 환경변수에 키가 있을 때만 실행된다.
@EnabledIfEnvironmentVariable(named = "LH_SERVICE_KEY", matches = ".+")
class LhNoticeClientManualTest {

    @Test
    void fetchNoticePage() {
        LhNoticeClient client = new LhNoticeClient(
                RestClient.builder(),
                new LhApiProperties(System.getenv("LH_SERVICE_KEY")));

        JsonNode response = client.fetchNoticePage(
                "06", LocalDate.now().minusMonths(2), LocalDate.now(), 1, 10);

        System.out.println(response.toPrettyString());
        assertThat(response.isArray()).isTrue();
    }

    @Test
    void fetchDetailAndSupplyFromListItem() {
        LhNoticeClient client = new LhNoticeClient(
                RestClient.builder(),
                new LhApiProperties(System.getenv("LH_SERVICE_KEY")));

        // 1. 목록에서 행복주택(063) 공고 한 건을 고른다
        JsonNode list = client.fetchNoticePage(
                "06", LocalDate.now().minusMonths(2), LocalDate.now(), 1, 50);
        JsonNode notice = null;
        for (JsonNode item : list.get(1).path("dsList")) {
            if ("063".equals(item.path("SPL_INF_TP_CD").asString())) {
                notice = item;
                break;
            }
        }
        assertThat(notice).isNotNull();
        System.out.println("고른 공고: " + notice.path("PAN_NM").asString());

        // 2. 목록 값으로 상세·공급정보 요청을 만든다
        LhDetailRequest request = new LhDetailRequest(
                notice.path("PAN_ID").asString(),
                notice.path("SPL_INF_TP_CD").asString(),
                notice.path("CCR_CNNT_SYS_DS_CD").asString(),
                notice.path("UPP_AIS_TP_CD").asString(),
                notice.path("AIS_TP_CD").asString());

        // 3. 호출하고, 두 번째 객체에 어떤 데이터셋이 왔는지 이름만 출력한다
        JsonNode detail = client.fetchDetail(request);
        JsonNode supply = client.fetchSupply(request);
        System.out.println("상세정보 데이터셋: " + detail.get(1).propertyNames());
        System.out.println("공급정보 데이터셋: " + supply.get(1).propertyNames());
        System.out.println("상세정보 원본:\n" + detail.toPrettyString());

        assertThat(detail.isArray()).isTrue();
        assertThat(supply.isArray()).isTrue();
    }
}
