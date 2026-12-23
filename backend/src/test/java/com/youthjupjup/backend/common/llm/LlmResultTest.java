package com.youthjupjup.backend.common.llm;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// LlmResult가 "성공이면 값만, 실패면 이유만" 규칙을 지키는지 확인한다
class LlmResultTest {

    @Test
    void 성공은_값만_있다() {
        LlmResult<String> result = LlmResult.success("답변");

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.value()).isEqualTo("답변");
        assertThat(result.failure()).isNull();
    }

    @Test
    void 실패는_이유만_있다() {
        LlmResult<String> result = LlmResult.failure(LlmFailure.TIMEOUT);

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.value()).isNull();
        assertThat(result.failure()).isEqualTo(LlmFailure.TIMEOUT);
    }

    @Test
    void 성공인데_값이_null이면_만들_수_없다() {
        assertThatThrownBy(() -> LlmResult.success(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 값과_실패_이유가_둘_다_있으면_만들_수_없다() {
        assertThatThrownBy(() -> new LlmResult<>("답변", LlmFailure.API_ERROR))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
