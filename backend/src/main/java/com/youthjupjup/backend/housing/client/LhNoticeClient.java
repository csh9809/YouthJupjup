package com.youthjupjup.backend.housing.client;

import com.youthjupjup.backend.housing.config.LhApiProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Component
public class LhNoticeClient {

    private static final String BASE_URL = "https://apis.data.go.kr/B552555";
    private static final String LIST_PATH = "/lhLeaseNoticeInfo1/lhLeaseNoticeInfo1";
    private static final DateTimeFormatter YMD = DateTimeFormatter.BASIC_ISO_DATE;

    private final RestClient restClient;
    private final String serviceKey;

    public LhNoticeClient(RestClient.Builder builder, LhApiProperties properties) {
        this.restClient = builder.baseUrl(BASE_URL).build();
        this.serviceKey = URLDecoder.decode(properties.serviceKey(), StandardCharsets.UTF_8);
    }

    public JsonNode fetchNoticePage(String uppAisTpCd, LocalDate from, LocalDate to, int page, int pageSize) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(LIST_PATH)
                        .queryParam("serviceKey", "{serviceKey}")
                        .queryParam("PG_SZ", pageSize)
                        .queryParam("PAGE", page)
                        .queryParam("UPP_AIS_TP_CD", uppAisTpCd)
                        .queryParam("PAN_ST_DT", from.format(YMD))
                        .queryParam("PAN_ED_DT", to.format(YMD))
                        .build(serviceKey))
                .retrieve()
                .body(JsonNode.class);
    }
}
