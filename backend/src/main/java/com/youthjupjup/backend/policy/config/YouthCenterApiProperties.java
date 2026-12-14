package com.youthjupjup.backend.policy.config;

import org.springframework.boot.context.properties.ConfigurationProperties;


// 설정 값 읽는 클래스,즉 POLICY_API_KEY를 안전하게 꺼내 쓰기위한 클래스
@ConfigurationProperties(prefix = "youthjupjup.api.youthcenter")
public record YouthCenterApiProperties(String policyKey) {
}