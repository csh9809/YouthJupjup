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
    private static final int MAX_ATTEMPTS = 3;               // 최대 시도 횟수 (첫 시도 1번 + 재시도 2번)
    private static final long FIRST_WAIT_MILLIS = 1000;      // 첫 실패 뒤 대기 시간(1초). 실패할 때마다 2배로 늘어남

    private final RestClient restClient;
    private final String policyKey;

    // RestClient.Builder는 스프링이 만들어서 넣어 준다.
    // application.yaml의 spring.http.clients.* 타임아웃(연결 5초, 응답 30초)이 이 빌더로 만든 클라이언트에 적용된다.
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
                // 다시 하면 성공할 수 있는 오류만 잡는다: 네트워크 오류·시간 초과, 서버 오류(5xx).
                // 인증키 오류 같은 4xx는 다시 해도 같으므로 잡지 않고 바로 실패시킨다.
            } catch (ResourceAccessException | HttpServerErrorException e) {
                // 오류 메시지 전체 대신 종류만 쓴다. 메시지에 요청 주소(인증키 포함)가 들어갈 수 있어서 로그에 남기지 않으려는 것
                String reason = e.getClass().getSimpleName();

                // 마지막 시도까지 실패하면 포기한다. 원래 예외를 붙이지 않는 것도 인증키 노출을 막기 위해서다
                if (attempt == MAX_ATTEMPTS) {
                    throw new IllegalStateException(
                            "온통청년 API 호출 실패 (pageNum=" + pageNum
                                    + ", " + MAX_ATTEMPTS + "회 시도, 원인=" + reason + ")");
                }

                log.warn("온통청년 API 호출 실패, 다시 시도합니다. (pageNum={}, {}/{}회, 원인={})",
                        pageNum, attempt, MAX_ATTEMPTS, reason);
                sleep(waitMillis);
                waitMillis *= 2;   // 1초 → 2초. 서버가 힘든 상태일 때 바로 다시 두드리지 않으려고 대기 시간을 늘림
            }
        }
        // 위 반복문 안에서 항상 return 하거나 throw 하므로 여기까지 올 일은 없다. 자바 문법상 필요해서 둔 줄
        throw new IllegalStateException("온통청년 API 호출 반복문이 비정상 종료되었습니다.");
    }

    // 실제로 요청을 보내는 메서드
    private JsonNode requestPage(int pageNum, int pageSize) {
        return restClient.get()
                // 주소 뒤에 ?apiKeyNm=...&pageNum=...&pageSize=...&rtnType=json 을 붙여서 요청 주소를 만든다
                .uri(uriBuilder -> uriBuilder
                        .path(POLICY_PATH)
                        .queryParam("apiKeyNm", policyKey)
                        .queryParam("pageNum", pageNum)
                        .queryParam("pageSize", pageSize)
                        .queryParam("rtnType", "json") //응답타입 json
                        .build())
                .retrieve()                  // 요청을 보내고, 4xx·5xx 응답이면 예외를 던진다
                .body(JsonNode.class);       // 응답 본문을 JSON 트리(JsonNode)로 읽는다
    }

    // 다시 시도하기 전에 잠깐 기다리기
    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            // 기다리는 중에 중단 신호(앱 종료 등)가 오면 "중단됨" 표시를 다시 남기고 수집을 멈춘다
            Thread.currentThread().interrupt();
            throw new IllegalStateException("온통청년 API 재시도 대기 중 중단되었습니다.");
        }
    }
}