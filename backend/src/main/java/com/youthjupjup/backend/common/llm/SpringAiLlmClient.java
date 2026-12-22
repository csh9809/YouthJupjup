package com.youthjupjup.backend.common.llm;

import com.google.genai.errors.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.InterruptedIOException;
import java.util.concurrent.TimeoutException;

// LlmClient의 Spring AI 구현. 어떤 실패도 예외로 내보내지 않고 LlmResult.failure로 바꾼다
// 성공·실패 모든 호출을 llm_usage에 기록한다
// 로그에는 프롬프트·응답 내용을 남기지 않는다 (상담에는 개인 정보가 들어갈 수 있다)
@Slf4j
@Component
public class SpringAiLlmClient implements LlmClient {

    private final ChatClient chatClient;
    private final LlmUsageRecorder recorder;
    private final String model;   // 실패해서 응답이 없어도 어떤 모델을 불렀는지 남기려고 설정에서 받는다

    public SpringAiLlmClient(ChatClient.Builder builder, LlmUsageRecorder recorder,
                             @Value("${spring.ai.google.genai.chat.model}") String model) {
        this.chatClient = builder.build();
        this.recorder = recorder;
        this.model = model;
    }

    @Override
    public <T> LlmResult<T> call(LlmFeature feature, String systemPrompt, String userPrompt, Class<T> responseType) {
        long start = System.nanoTime();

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
            record(feature, null, failure, start);            // 응답이 없으니 토큰은 모름
            return LlmResult.failure(failure);
        }

        // 2) 바꾸기: 여기서 실패하면 응답 형식의 문제
        LlmResult<T> result = toResult(feature, response, converter, responseType);
        record(feature, response, result.failure(), start);   // 형식 실패여도 응답은 받았으니 토큰을 안다
        return result;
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

    // 사용량 기록. DB 문제로 기록이 실패해도 이미 받은 LLM 결과는 그대로 돌려준다
    private void record(LlmFeature feature, ChatResponse response, LlmFailure failure, long start) {
        Usage usage = (response == null || response.getMetadata() == null) ? null : response.getMetadata().getUsage();
        int elapsedMs = (int) ((System.nanoTime() - start) / 1_000_000);
        try {
            recorder.record(new LlmUsage(feature, model,
                    usage == null ? null : usage.getPromptTokens(),
                    usage == null ? null : usage.getCompletionTokens(),
                    failure, elapsedMs));
        } catch (RuntimeException e) {
            log.warn("LLM 사용량 기록 실패: 기능 {} ({})", feature, e.getClass().getSimpleName());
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
