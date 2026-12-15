package com.youthjupjup.backend.policy.client;

import com.youthjupjup.backend.policy.config.YouthCenterApiProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

// 온통청년 정책 API 호출 클라이언트
@Component
public class YouthCenterPolicyClient {

    private static final String BASE_URL = "https://www.youthcenter.go.kr";
    private static final String POLICY_PATH = "/go/ythip/getPlcy";

    private final RestClient restClient;
    private final String policyKey;

    public YouthCenterPolicyClient(RestClient.Builder builder, YouthCenterApiProperties properties) {
        this.restClient = builder.baseUrl(BASE_URL).build();
        this.policyKey = properties.policyKey();
    }

    // 실제로 요청을 보내는 메서드
    public JsonNode fetchPage(int pageNum, int pageSize) {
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
}
