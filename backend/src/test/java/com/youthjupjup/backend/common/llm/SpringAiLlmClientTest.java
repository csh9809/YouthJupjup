package com.youthjupjup.backend.common.llm;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

import java.net.SocketTimeoutException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

// 가짜 Gemini(ChatModel)로 실패 처리와 사용량 기록을 API·DB 없이 확인한다
class SpringAiLlmClientTest {

    record SkyColor(String color, String reason) {}

    private final LlmUsageRecorder recorder = mock(LlmUsageRecorder.class);

    @Test
    void 성공하면_결과를_돌려주고_토큰까지_기록한다() {
        LlmResult<SkyColor> result = client(prompt -> answer("{\"color\": \"파란색\", \"reason\": \"산란\"}", 120, 30))
                .call(LlmFeature.LH_STRUCTURING, "규칙", "데이터", SkyColor.class);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.value()).isEqualTo(new SkyColor("파란색", "산란"));
        LlmUsage usage = recorded();
        assertThat(usage.getFeature()).isEqualTo(LlmFeature.LH_STRUCTURING);
        assertThat(usage.getModel()).isEqualTo("test-model");
        assertThat(usage.isSuccess()).isTrue();
        assertThat(usage.getFailure()).isNull();
        assertThat(usage.getInputTokens()).isEqualTo(120);
        assertThat(usage.getOutputTokens()).isEqualTo(30);
    }

    @Test
    void 문장으로_받으면_응답을_그대로_돌려준다() {
        LlmResult<String> result = client(prompt -> answer("파란색이에요", 10, 3))
                .call(LlmFeature.COUNSELING, "규칙", "질문", String.class);

        assertThat(result.value()).isEqualTo("파란색이에요");
    }

    @Test
    void 시간_초과는_예외_대신_TIMEOUT으로_돌려주고_토큰_없이_기록한다() {
        LlmResult<String> result = client(prompt -> {
            throw new RuntimeException("Failed to generate content", new SocketTimeoutException("timeout"));
        }).call(LlmFeature.COUNSELING, "규칙", "질문", String.class);

        assertThat(result.failure()).isEqualTo(LlmFailure.TIMEOUT);
        LlmUsage usage = recorded();
        assertThat(usage.isSuccess()).isFalse();
        assertThat(usage.getFailure()).isEqualTo(LlmFailure.TIMEOUT);
        assertThat(usage.getInputTokens()).isNull();
        assertThat(usage.getOutputTokens()).isNull();
    }

    @Test
    void 그_밖의_호출_실패는_API_ERROR로_돌려준다() {
        LlmResult<String> result = client(prompt -> {
            throw new IllegalStateException("서버 오류");
        }).call(LlmFeature.COUNSELING, "규칙", "질문", String.class);

        assertThat(result.failure()).isEqualTo(LlmFailure.API_ERROR);
        assertThat(recorded().getFailure()).isEqualTo(LlmFailure.API_ERROR);
    }

    @Test
    void 응답이_JSON이_아니면_INVALID_RESPONSE로_돌려주고_토큰은_기록한다() {
        LlmResult<SkyColor> result = client(prompt -> answer("하늘은 파랗습니다", 50, 8))
                .call(LlmFeature.LH_STRUCTURING, "규칙", "데이터", SkyColor.class);

        assertThat(result.failure()).isEqualTo(LlmFailure.INVALID_RESPONSE);
        LlmUsage usage = recorded();
        assertThat(usage.getFailure()).isEqualTo(LlmFailure.INVALID_RESPONSE);
        assertThat(usage.getInputTokens()).isEqualTo(50);   // 응답은 받았으니 비용은 나갔다
    }

    @Test
    void 응답이_비어_있으면_INVALID_RESPONSE로_돌려준다() {
        LlmResult<String> result = client(prompt -> answer("  ", 5, 0))
                .call(LlmFeature.COUNSELING, "규칙", "질문", String.class);

        assertThat(result.failure()).isEqualTo(LlmFailure.INVALID_RESPONSE);
    }

    @Test
    void 사용량_기록이_실패해도_LLM_결과는_그대로_돌려준다() {
        doThrow(new RuntimeException("DB 연결 끊김")).when(recorder).record(any());

        LlmResult<String> result = client(prompt -> answer("파란색", 10, 3))
                .call(LlmFeature.COUNSELING, "규칙", "질문", String.class);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.value()).isEqualTo("파란색");
    }

    private SpringAiLlmClient client(ChatModel fake) {
        return new SpringAiLlmClient(ChatClient.builder(fake), recorder, "test-model");
    }

    private static ChatResponse answer(String text, int inputTokens, int outputTokens) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))),
                ChatResponseMetadata.builder().usage(new DefaultUsage(inputTokens, outputTokens)).build());
    }

    private LlmUsage recorded() {
        ArgumentCaptor<LlmUsage> captor = ArgumentCaptor.forClass(LlmUsage.class);
        verify(recorder).record(captor.capture());
        return captor.getValue();
    }
}
