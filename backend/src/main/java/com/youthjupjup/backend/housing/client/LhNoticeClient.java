package com.youthjupjup.backend.housing.client;

import com.youthjupjup.backend.housing.config.LhApiProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

@Component
public class LhNoticeClient {

    private static final String BASE_URL = "https://apis.data.go.kr/B552555";
    private static final String LIST_PATH = "/lhLeaseNoticeInfo1/lhLeaseNoticeInfo1";
    private static final String DETAIL_PATH = "/lhLeaseNoticeDtlInfo1/getLeaseNoticeDtlInfo1";
    private static final String SUPPLY_PATH = "/lhLeaseNoticeSplInfo1/getLeaseNoticeSplInfo1";
    private static final DateTimeFormatter YMD = DateTimeFormatter.BASIC_ISO_DATE;

    private final RestClient restClient;
    private final String serviceKey;

    // 제한 시간은 스프링이 넣어 주는 빌더에 이미 들어 있다 (application.yaml의 spring.http.clients: 연결 5초, 응답 30초)
    // 여기서 requestFactory를 따로 지정하면 그 설정을 덮어쓰니 지정하지 않는다
    public LhNoticeClient(RestClient.Builder builder, LhApiProperties properties) {
        this.restClient = builder.baseUrl(BASE_URL).build();
        this.serviceKey = URLDecoder.decode(properties.serviceKey(), StandardCharsets.UTF_8);
    }

    public JsonNode fetchNoticePage(String uppAisTpCd, LocalDate from, LocalDate to, int page, int pageSize) {
        return fetchNoticePage(uppAisTpCd, from, to, null, page, pageSize);
    }

    // closingFrom이 있으면 마감일이 그날 이후인 공고만 조회한다 (아직 신청 가능한 공고)
    public JsonNode fetchNoticePage(String uppAisTpCd, LocalDate from, LocalDate to,
                                    LocalDate closingFrom, int page, int pageSize) {
        Optional<LocalDate> closing = Optional.ofNullable(closingFrom);
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(LIST_PATH)
                        .queryParam("serviceKey", "{serviceKey}")
                        .queryParam("PG_SZ", pageSize)
                        .queryParam("PAGE", page)
                        .queryParam("UPP_AIS_TP_CD", uppAisTpCd)
                        .queryParam("PAN_ST_DT", from.format(YMD))
                        .queryParam("PAN_ED_DT", to.format(YMD))
                        .queryParamIfPresent("CLSG_ST_DT", closing.map(d -> d.format(YMD)))
                        .queryParamIfPresent("CLSG_ED_DT", closing.map(d -> d.plusYears(1).format(YMD)))
                        .build(serviceKey))
                .retrieve()
                .body(JsonNode.class);
    }

    public JsonNode fetchDetail(LhDetailRequest request) {
        return fetchByNotice(DETAIL_PATH, request);
    }

    public JsonNode fetchSupply(LhDetailRequest request) {
        return fetchByNotice(SUPPLY_PATH, request);
    }

    private JsonNode fetchByNotice(String path, LhDetailRequest request) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(path)
                        .queryParam("serviceKey", "{serviceKey}")
                        .queryParam("PAN_ID", request.panId())
                        .queryParam("SPL_INF_TP_CD", request.splInfTpCd())
                        .queryParam("CCR_CNNT_SYS_DS_CD", request.ccrCnntSysDsCd())
                        .queryParam("UPP_AIS_TP_CD", request.uppAisTpCd())
                        .queryParamIfPresent("AIS_TP_CD", Optional.ofNullable(request.aisTpCd()))
                        .build(serviceKey))
                .retrieve()
                .body(JsonNode.class);
    }
}
