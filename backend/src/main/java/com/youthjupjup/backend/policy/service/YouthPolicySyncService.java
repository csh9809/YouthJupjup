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

        while (true) {
            JsonNode response = client.fetchPage(pageNum, PAGE_SIZE);

            if (response.path("resultCode").asInt() != 200) {
                throw new IllegalStateException(
                        "온통청년 API 오류: " + response.path("resultMessage").asString());
            }

            JsonNode list = response.path("result").path("youthPolicyList");
            if (list.size() == 0) {
                break;
            }

            savedPolicies += Objects.requireNonNull(
                    transactionTemplate.execute(status -> savePage(list)));
            received += list.size();
            log.info("정책 수집 진행: {}페이지 완료 (받은 건수 {}, 서비스 저장 {})",
                    pageNum, received, savedPolicies);

            int totCount = response.path("result").path("pagging").path("totCount").asInt();
            if (received >= totCount) {
                break;
            }
            pageNum++;
        }

        log.info("정책 수집 종료: 받은 건수 {}, 서비스 저장(승인 정책) {}", received, savedPolicies);
    }

    // 한 페이지 저장
    private int savePage(JsonNode list) {
        int saved = 0;
        for (JsonNode item : list) {
            String plcyNo = item.path("plcyNo").asString();
            if (plcyNo.isBlank()) {
                log.warn("정책번호가 없는 항목을 건너뜁니다.");
                continue;
            }

            saveRaw(plcyNo, item.toString());

            if (APPROVED_CODE.equals(item.path("plcyAprvSttsCd").asString())) {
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
        String plcyNm = item.path("plcyNm").asString();
        String aprvCd = item.path("plcyAprvSttsCd").asString();
        LocalDateTime frstRegDt = parseDateTime(item.path("frstRegDt").asString());
        LocalDateTime lastMdfcnDt = parseDateTime(item.path("lastMdfcnDt").asString());

        policyRepository.findById(plcyNo).ifPresentOrElse(
                policy -> policy.update(plcyNm, aprvCd, frstRegDt, lastMdfcnDt),
                () -> policyRepository.save(
                        new YouthPolicy(plcyNo, plcyNm, aprvCd, frstRegDt, lastMdfcnDt)));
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