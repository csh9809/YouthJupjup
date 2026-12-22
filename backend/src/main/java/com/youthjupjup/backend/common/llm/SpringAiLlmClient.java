package com.youthjupjup.backend.common.llm;

import com.google.genai.errors.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.stereotype.Component;

import java.io.InterruptedIOException;
import java.util.concurrent.TimeoutException;

// LlmClient의 Spring AI 구현. 어떤 실패도 예외로 내보내지 않고 LlmResult.failure로 바꾼다
// 로그에는 프롬프트·응답 내용을 남기지 않는다 (상담에는 개인 정보가 들어갈 수 있다)
@Slf4j
@Component
public class SpringAiLlmClient implements LlmClient {

    private final ChatClient chatClient;

    public SpringAiLlmClient(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @Override
    public <T> LlmResult<T> call(LlmFeature feature, String systemPrompt, String userPrompt, Class<T> responseType) {
        // record로 받을 때만 "이 JSON 모양으로 답하라"는 지시를 붙인다. 문장(String)이면 그대로
        BeanOutputConverter<T> converter =
                responseType == String.class ? null : new BeanOutputConverter<>(responseType);
        String user = converter == null ? userPrompt : userPrompt + "\n\n" + converter.getFormat();

        // 1) 부르기: 여기서 실패하면 호출 자체의 문제 (시간 초과 또는 API 오류)
        ChatResponse response;
        try {
            response = chatClient.prompt()
                    .system(systemPrompt)
                    .user(user)
                    .call()
                    .chatResponse();
        } catch (RuntimeException e) {
            LlmFailure failure = isTimeout(e) ? LlmFailure.TIMEOUT : LlmFailure.API_ERROR;
            log.warn("LLM 호출 실패: 기능 {}, {} ({})", feature, failure, describe(e));
            return LlmResult.failure(failure);
        }

        // 2) 바꾸기: 여기서 실패하면 응답 형식의 문제
        return toResult(feature, response, converter, responseType);
    }

    private <T> LlmResult<T> toResult(LlmFeature feature, ChatResponse response,
                                      BeanOutputConverter<T> converter, Class<T> responseType) {
        String text = (response == null || response.getResult() == null)
                ? null : response.getResult().getOutput().getText();
        if (text == null || text.isBlank()) {
            log.warn("LLM 응답이 비어 있음: 기능 {}", feature);
            return LlmResult.failure(LlmFailure.INVALID_RESPONSE);
        }
        if (converter == null) {
            return LlmResult.success(responseType.cast(text));   // 상담처럼 문장 그대로
        }
        try {
            T value = converter.convert(text);
            return value == null ? LlmResult.failure(LlmFailure.INVALID_RESPONSE) : LlmResult.success(value);
        } catch (RuntimeException e) {
            log.warn("LLM 응답을 {}로 바꾸지 못함: 기능 {} ({})",
                    responseType.getSimpleName(), feature, e.getClass().getSimpleName());
            return LlmResult.failure(LlmFailure.INVALID_RESPONSE);
        }
    }

    // 로그용 실패 원인: Gemini API 오류면 예외 종류와 HTTP 상태 코드, 아니면 가장 안쪽 원인의 종류
    // (메시지는 남기지 않는다. 요청 내용이 섞일 수 있다)
    private String describe(Throwable e) {
        Throwable root = e;
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ApiException api) {
                return t.getClass().getSimpleName() + " " + api.code();
            }
            root = t;
        }
        return root.getClass().getSimpleName();
    }

    // 예외의 원인을 끝까지 따라가며 시간 초과가 있었는지 본다
    // (Gemini 라이브러리는 통신 시간 초과를 자기 예외로 한 번 감싸서 던진다)
    private boolean isTimeout(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof InterruptedIOException || t instanceof TimeoutException) {
                return true;
            }
        }
        return false;
    }
}
