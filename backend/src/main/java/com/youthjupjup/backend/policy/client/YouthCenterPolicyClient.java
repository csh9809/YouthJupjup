package com.youthjupjup.backend.policy.client;

import com.youthjupjup.backend.policy.config.YouthCenterApiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

// 온통청년 정책 API 호출 클라이언트
@Slf4j
@Component
public class YouthCenterPolicyClient {

    private static final String BASE_URL = "https://www.youthcenter.go.kr";
    private static final String POLICY_PATH = "/go/ythip/getPlcy";
    private static final int MAX_ATTEMPTS = 3;
    private static final long FIRST_WAIT_MILLIS = 1000;

    private final RestClient restClient;
    private final String policyKey;

    public YouthCenterPolicyClient(RestClient.Builder builder, YouthCenterApiProperties properties) {
        this.restClient = builder.baseUrl(BASE_URL).build();
        this.policyKey = properties.policyKey();
    }

    // 한 페이지 가져오기 (일시적인 실패는 최대 3번까지 다시 시도)
    public JsonNode fetchPage(int pageNum, int pageSize) {
        long waitMillis = FIRST_WAIT_MILLIS;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return requestPage(pageNum, pageSize);
            } catch (ResourceAccessException | HttpServerErrorException e) {
                String reason = e.getClass().getSimpleName();

                if (attempt == MAX_ATTEMPTS) {
                    throw new IllegalStateException(
                            "온통청년 API 호출 실패 (pageNum=" + pageNum
                                    + ", " + MAX_ATTEMPTS + "회 시도, 원인=" + reason + ")");
                }

                log.warn("온통청년 API 호출 실패, 다시 시도합니다. (pageNum={}, {}/{}회, 원인={})",
                        pageNum, attempt, MAX_ATTEMPTS, reason);
                sleep(waitMillis);
                waitMillis *= 2;
            }
        }
        throw new IllegalStateException("온통청년 API 호출 반복문이 비정상 종료되었습니다.");
    }

    // 실제로 요청을 보내는 메서드
    private JsonNode requestPage(int pageNum, int pageSize) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(POLICY_PATH)
                        .queryParam("apiKeyNm", policyKey)
                        .queryParam("pageNum", pageNum)
                        .queryParam("pageSize", pageSize)
                        .queryParam("rtnType", "json") //응답타입 json
                        .build())
                .retrieve()
                .body(JsonNode.class);
    }

    // 다시 시도하기 전에 잠깐 기다리기
    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("온통청년 API 재시도 대기 중 중단되었습니다.");
        }
    }
}