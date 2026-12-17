package com.youthjupjup.backend.housing.client;

import com.youthjupjup.backend.housing.config.LhApiProperties;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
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
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);  // 연결은 보통 0.1초 안에 맺어짐
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(30);    // 측정한 평균 응답 1.6초에 여유를 둠

    private final RestClient restClient;
    private final String serviceKey;

    public LhNoticeClient(RestClient.Builder builder, LhApiProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(CONNECT_TIMEOUT);
        requestFactory.setReadTimeout(READ_TIMEOUT);

        this.restClient = builder
                .baseUrl(BASE_URL)
                .requestFactory(requestFactory)
                .build();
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
