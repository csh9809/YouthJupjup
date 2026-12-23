package com.youthjupjup.backend.common.llm;

// 모든 LLM 호출의 입구. 정책·LH·상담이 이 인터페이스만 쓴다
// 실패·시간 초과는 예외 대신 빈 결과(LlmResult.failure)로 돌려준다
public interface LlmClient {

    // systemPrompt: 역할·규칙·출력 형식 / userPrompt: 이번에 처리할 데이터
    // responseType: 응답 JSON을 바꿀 타입 (예: record, 상담처럼 문장이면 String)
    <T> LlmResult<T> call(LlmFeature feature, String systemPrompt, String userPrompt, Class<T> responseType);
}
