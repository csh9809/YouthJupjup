package com.youthjupjup.backend.common.llm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

// 타임아웃을 아주 짧게 줘서, 시간 초과가 예외가 아니라 TIMEOUT 결과로 바뀌는지 실제 Gemini로 확인한다
@SpringBootTest(properties = "youthjupjup.llm.timeout=1ms")
@EnabledIfEnvironmentVariable(named = "GEMINI_API_KEY", matches = ".+")
class SpringAiLlmClientTimeoutManualTest {

    @Autowired
    LlmClient llmClient;

    @Test
    void 시간_초과는_예외_대신_TIMEOUT으로_돌려준다() {
        long start = System.currentTimeMillis();
        LlmResult<String> result = llmClient.call(LlmFeature.COUNSELING,
                "너는 짧게 답하는 도우미다.", "안녕?", String.class);

        System.out.println("타임아웃 결과: " + result + " (" + (System.currentTimeMillis() - start) + "ms)");
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.failure()).isEqualTo(LlmFailure.TIMEOUT);
    }
}
