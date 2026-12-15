package com.youthjupjup.backend.policy.client;

import com.youthjupjup.backend.policy.config.YouthCenterApiProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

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

    public JsonNode fetchPage(int pageNum, int pageSize) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(POLICY_PATH)
                        .queryParam("apiKeyNm", policyKey)
                        .queryParam("pageNum", pageNum)
                        .queryParam("pageSize", pageSize)
                        .queryParam("rtnType", "json")
                        .build())
                .retrieve()
                .body(JsonNode.class);
    }
}
