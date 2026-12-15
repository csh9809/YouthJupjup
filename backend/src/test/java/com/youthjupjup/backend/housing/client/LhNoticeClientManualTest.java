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
}
