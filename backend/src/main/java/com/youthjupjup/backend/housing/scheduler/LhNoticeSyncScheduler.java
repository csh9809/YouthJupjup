package com.youthjupjup.backend.housing.scheduler;

import com.youthjupjup.backend.housing.service.LhNoticeSyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.time.LocalDate;
import java.time.ZoneId;

// LH 청년 공고를 매일 정해진 시각에 수집한다. youthjupjup.sync.lh-enabled=true일 때만 등록된다
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "youthjupjup.sync.lh-enabled", havingValue = "true")
public class LhNoticeSyncScheduler {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final LhNoticeSyncService syncService;

    @Scheduled(cron = "${youthjupjup.sync.lh-cron}", zone = "Asia/Seoul")
    public void run() {
        log.info("LH 공고 수집을 시작합니다.");
        try {
            syncService.sync(LocalDate.now(KST));
            log.info("LH 공고 수집이 끝났습니다.");
        } catch (RestClientException e) {
            // 메시지에는 인증키가 든 URL이 들어갈 수 있어서 예외 종류만 남긴다
            log.error("LH 공고 수집 실패: 목록 API 호출 오류 ({})", e.getClass().getSimpleName());
        } catch (RuntimeException e) {
            // 응답 이상, DB 오류, 코드 버그. URL이 없으니 원인 추적을 위해 스택트레이스까지 남긴다
            log.error("LH 공고 수집 실패: 예상치 못한 오류", e);
        }
    }
}
