package com.youthjupjup.backend.policy.runner;

import com.youthjupjup.backend.policy.service.YouthPolicySyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "youthjupjup.sync.policy-initial-enabled", havingValue = "true")
public class YouthPolicyInitialSyncRunner implements ApplicationRunner {

    private final YouthPolicySyncService syncService;

    @Override
    public void run(ApplicationArguments args) {
        log.info("온통청년 정책 최초 수집을 시작합니다.");
        syncService.syncAll();
        log.info("온통청년 정책 최초 수집이 끝났습니다.");
    }
}