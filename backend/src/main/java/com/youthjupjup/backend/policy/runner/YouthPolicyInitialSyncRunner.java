package com.youthjupjup.backend.policy.runner;

import com.youthjupjup.backend.policy.service.YouthPolicySyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

// 앱이 켜진 직후 최초수집을 자동으로 시작시키는 스위치
// ApplicationRunner는 스프링 부트의 약속입니다.
// 이걸 구현한 빈이 있으면 앱이 완전히 켜진 직후에 run 메서드를 한 번 실행해 줍니다.
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "youthjupjup.sync.policy-initial-enabled", havingValue = "true") // yaml에서 true,false 선택
public class YouthPolicyInitialSyncRunner implements ApplicationRunner {

    private final YouthPolicySyncService syncService;

    @Override
    public void run(ApplicationArguments args) {
        log.info("온통청년 정책 최초 수집을 시작합니다.");
        syncService.syncAll();
        log.info("온통청년 정책 최초 수집이 끝났습니다.");
    }
}