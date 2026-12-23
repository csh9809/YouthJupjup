package com.youthjupjup.backend.common.llm;

// LLM을 부른 기능. 사용량 기록과 관리자 화면(S24)에서 기능별로 나눠 보는 데 쓴다
public enum LlmFeature {
    POLICY_STRUCTURING,   // S4 정책 자격요건 구조화
    LH_STRUCTURING,       // S6 LH 신청자격 구조화
    COUNSELING            // S17 AI 상담
}
