package com.youthjupjup.backend.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// @Scheduled 메서드를 동작시킨다 (LH 공고 수집, 이후 정책 변경분 수집 등에서 공용)
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
