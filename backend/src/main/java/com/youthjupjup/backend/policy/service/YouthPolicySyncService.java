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

    private static final int PAGE_SIZE = 800;              // 한 번에 받을 건수 (800으로 호출해 정상 응답 확인)
    private static final String APPROVED_CODE = "0044002"; // 승인 상태 코드. 서비스 테이블에는 이 코드만 저장
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final YouthCenterPolicyClient client;
    private final YouthPolicyRawRepository rawRepository;
    private final YouthPolicyRepository policyRepository;
    private final TransactionTemplate transactionTemplate;  //트랜잭션 코드를 직접 열고 닫게해주는 도구

    // 전체 수집
    // 흐름: 페이지 요청 → 응답 검증 → 한 페이지씩 저장 → 끝난 뒤 전체 건수와 대조
    public void syncAll() {
        int pageNum = 1;
        int received = 0;
        int savedPolicies = 0;
        int totCount = 0;

        while (true) {
            JsonNode response = client.fetchPage(pageNum, PAGE_SIZE);

            // 요청이 도착해도 본문의 resultCode가 200이 아니면 실패로 본다
            if (response.path("resultCode").asInt() != 200) {
                throw new IllegalStateException(
                        "온통청년 API 오류: " + response.path("resultMessage").asString());
            }

            JsonNode result = response.path("result");

            // totCount가 응답에 없으면 asInt()가 0을 주고, 그러면 첫 페이지만 받고 "정상 종료"처럼 끝난다.
            // 그걸 막으려고 0 이하이면 조용히 넘어가지 않고 예외로 멈춘다.
            totCount = result.path("pagging").path("totCount").asInt();
            if (totCount <= 0) {
                throw new IllegalStateException(
                        "온통청년 API 응답의 전체 건수(totCount)가 없거나 0입니다. (pageNum=" + pageNum + ")");
            }

            // 목록 항목이 아예 없는 이상 응답(예외)과, 데이터가 끝나서 빈 배열 []이 온 정상 종료(break)를 구분한다
            JsonNode list = result.path("youthPolicyList");
            if (!list.isArray()) {
                throw new IllegalStateException(
                        "온통청년 API 응답에 정책 목록(youthPolicyList)이 없습니다. (pageNum=" + pageNum + ")");
            }
            if (list.size() == 0) {
                break;
            }

            // 한 페이지를 한 트랜잭션으로 묶는다.
            // 페이지 안에서는 원본과 정리본이 같이 저장되거나 같이 취소되고, 중간에 실패해도 앞 페이지 저장분은 남는다.
            // execute()는 null을 돌려줄 수 있는 타입이라 requireNonNull로 감쌌다.
            savedPolicies += Objects.requireNonNull(
                    transactionTemplate.execute(status -> savePage(list)));
            received += list.size();
            log.info("정책 수집 진행: {}페이지 완료 (받은 건수 {}, 서비스 저장 {})",
                    pageNum, received, savedPolicies);

            // 전체 건수만큼 받았으면 마지막 페이지다
            if (received >= totCount) {
                break;
            }
            pageNum++;
        }

        log.info("정책 수집 종료: 받은 건수 {}, 서비스 저장(승인 정책) {}", received, savedPolicies);

        // 수집하는 동안 API 쪽 데이터가 추가·삭제되면 페이지 경계에서 일부가 빠질 수 있어서, 끝난 뒤 한 번 대조한다
        if (received != totCount) {
            log.warn("받은 건수({})가 전체 건수({})와 다릅니다. 수집 중 API 데이터가 바뀌었거나 일부가 빠졌을 수 있습니다.",
                    received, totCount);
        }
    }

    // 한 페이지 저장
    // 원본은 승인 여부와 관계없이 전부 저장하고, 정리본은 승인 정책만 저장한다
    private int savePage(JsonNode list) {
        int saved = 0;
        for (JsonNode item : list) {
            String plcyNo = text(item, "plcyNo");
            if (plcyNo.isBlank()) {
                log.warn("정책번호가 없는 항목을 건너뜁니다.");
                continue;
            }

            saveRaw(plcyNo, item.toString());   // item.toString()은 응답 JSON을 문자열 그대로 만든 것

            if (APPROVED_CODE.equals(text(item, "plcyAprvSttsCd"))) {
                savePolicy(plcyNo, item);
                saved++;
            }
        }
        return saved;
    }
    // 원본 저장 (있으면 수정, 없으면 추가)
    // 정책번호로 먼저 찾아서 있으면 수정만 하므로, 몇 번을 수집해도 같은 정책이 중복되지 않는다.
    // 조회한 엔티티의 값을 바꾸면 save()를 안 불러도 트랜잭션이 끝날 때 JPA가 자동으로 UPDATE한다 (값이 같으면 UPDATE 없음).
    private void saveRaw(String plcyNo, String payload) {
        rawRepository.findById(plcyNo).ifPresentOrElse(
                raw -> raw.updatePayload(payload),
                () -> rawRepository.save(new YouthPolicyRaw(plcyNo, payload)));
    }

    // 정리본 저장
    // 위 saveRaw와 같은 방식 (있으면 수정, 없으면 추가)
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
    // null을 "null"이라는 글자로 읽거나 NOT NULL 컬럼에 null을 넣는 문제를 막으려고 빈 문자열로 통일했다
    private String text(JsonNode node, String fieldName) {
        JsonNode value = node.path(fieldName);
        if (value.isMissingNode() || value.isNull()) {
            return "";
        }
        return value.asString();
    }

    //날짜 해석
    // API 날짜는 "yyyy-MM-dd HH:mm:ss" 형식이다. 비어 있거나 형식이 다르면 null로 저장하고 경고만 남긴다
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