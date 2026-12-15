package com.youthjupjup.backend.policy.service;

import com.youthjupjup.backend.policy.client.YouthCenterPolicyClient;
import com.youthjupjup.backend.policy.entity.YouthPolicy;
import com.youthjupjup.backend.policy.entity.YouthPolicyRaw;
import com.youthjupjup.backend.policy.repository.YouthPolicyRawRepository;
import com.youthjupjup.backend.policy.repository.YouthPolicyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class YouthPolicySyncService {

    private static final int PAGE_SIZE = 800;
    private static final String APPROVED_CODE = "0044002";
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final YouthCenterPolicyClient client;
    private final YouthPolicyRawRepository rawRepository;
    private final YouthPolicyRepository policyRepository;
    private final TransactionTemplate transactionTemplate;  //트랜잭션 코드를 직접 열고 닫게해주는 도구

    // 전체 수집
    public void syncAll() {
        int pageNum = 1;
        int received = 0;
        int savedPolicies = 0;
        int totCount = 0;

        while (true) {
            JsonNode response = client.fetchPage(pageNum, PAGE_SIZE);

            if (response.path("resultCode").asInt() != 200) {
                throw new IllegalStateException(
                        "온통청년 API 오류: " + response.path("resultMessage").asString());
            }

            JsonNode result = response.path("result");

            totCount = result.path("pagging").path("totCount").asInt();
            if (totCount <= 0) {
                throw new IllegalStateException(
                        "온통청년 API 응답의 전체 건수(totCount)가 없거나 0입니다. (pageNum=" + pageNum + ")");
            }

            JsonNode list = result.path("youthPolicyList");
            if (!list.isArray()) {
                throw new IllegalStateException(
                        "온통청년 API 응답에 정책 목록(youthPolicyList)이 없습니다. (pageNum=" + pageNum + ")");
            }
            if (list.size() == 0) {
                break;
            }

            savedPolicies += Objects.requireNonNull(
                    transactionTemplate.execute(status -> savePage(list)));
            received += list.size();
            log.info("정책 수집 진행: {}페이지 완료 (받은 건수 {}, 서비스 저장 {})",
                    pageNum, received, savedPolicies);

            if (received >= totCount) {
                break;
            }
            pageNum++;
        }

        log.info("정책 수집 종료: 받은 건수 {}, 서비스 저장(승인 정책) {}", received, savedPolicies);

        if (received != totCount) {
            log.warn("받은 건수({})가 전체 건수({})와 다릅니다. 수집 중 API 데이터가 바뀌었거나 일부가 빠졌을 수 있습니다.",
                    received, totCount);
        }
    }

    // 한 페이지 저장
    private int savePage(JsonNode list) {
        int saved = 0;
        for (JsonNode item : list) {
            String plcyNo = text(item, "plcyNo");
            if (plcyNo.isBlank()) {
                log.warn("정책번호가 없는 항목을 건너뜁니다.");
                continue;
            }

            saveRaw(plcyNo, item.toString());

            if (APPROVED_CODE.equals(text(item, "plcyAprvSttsCd"))) {
                savePolicy(plcyNo, item);
                saved++;
            }
        }
        return saved;
    }
    // 원본 저장 (있으면 수정, 없으면 추가)
    private void saveRaw(String plcyNo, String payload) {
        rawRepository.findById(plcyNo).ifPresentOrElse(
                raw -> raw.updatePayload(payload),
                () -> rawRepository.save(new YouthPolicyRaw(plcyNo, payload)));
    }

    // 정리본 저장
    private void savePolicy(String plcyNo, JsonNode item) {
        String plcyNm = text(item, "plcyNm");
        String aprvCd = text(item, "plcyAprvSttsCd");
        LocalDateTime frstRegDt = parseDateTime(text(item, "frstRegDt"));
        LocalDateTime lastMdfcnDt = parseDateTime(text(item, "lastMdfcnDt"));

        policyRepository.findById(plcyNo).ifPresentOrElse(
                policy -> policy.update(plcyNm, aprvCd, frstRegDt, lastMdfcnDt),
                () -> policyRepository.save(
                        new YouthPolicy(plcyNo, plcyNm, aprvCd, frstRegDt, lastMdfcnDt)));
    }

    // JSON 값을 문자열로 읽기 (항목이 없거나 null이면 빈 문자열)
    private String text(JsonNode node, String fieldName) {
        JsonNode value = node.path(fieldName);
        if (value.isMissingNode() || value.isNull()) {
            return "";
        }
        return value.asString();
    }

    //날짜 해석
    private LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value.trim(), DATE_TIME_FORMAT);
        } catch (DateTimeParseException e) {
            log.warn("날짜 형식을 해석하지 못했습니다: {}", value);
            return null;
        }
    }
}