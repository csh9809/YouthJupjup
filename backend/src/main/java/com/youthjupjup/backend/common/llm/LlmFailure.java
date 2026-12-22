package com.youthjupjup.backend.common.llm;

// LLM 호출이 빈 결과로 끝난 이유
public enum LlmFailure {
    TIMEOUT,            // 정해진 시간 안에 응답이 없음
    API_ERROR,          // 키 오류, 요청 한도 초과, 서버 오류 등 호출 자체가 실패
    INVALID_RESPONSE    // 응답은 왔지만 원하는 형식(JSON → record)으로 바꿀 수 없음
}
