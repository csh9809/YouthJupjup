package com.youthjupjup.backend.common.llm;

// LLM 호출 결과. 성공이면 value만, 실패면 failure만 있다. 실패해도 예외를 던지지 않는다
public record LlmResult<T>(T value, LlmFailure failure) {

    public LlmResult {
        if ((value == null) == (failure == null)) {
            throw new IllegalArgumentException("value와 failure 중 정확히 하나만 있어야 합니다");
        }
    }

    public static <T> LlmResult<T> success(T value) {
        return new LlmResult<>(value, null);
    }

    public static <T> LlmResult<T> failure(LlmFailure failure) {
        return new LlmResult<>(null, failure);
    }

    public boolean isSuccess() {
        return failure == null;
    }
}
