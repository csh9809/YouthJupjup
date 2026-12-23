package com.youthjupjup.backend.common.llm;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// REQUIRES_NEW 확인: 부르는 쪽 트랜잭션이 롤백돼도 사용량 기록은 남아야 한다 (로컬 DB 사용)
@SpringBootTest
class LlmUsageRecorderTest {

    @Autowired LlmUsageRecorder recorder;
    @Autowired LlmUsageRepository repository;
    @Autowired TransactionTemplate transactionTemplate;

    private final List<Long> created = new ArrayList<>();

    @Test
    void 바깥_트랜잭션이_롤백돼도_기록은_남는다() {
        LlmUsage usage = new LlmUsage(LlmFeature.LH_STRUCTURING, "test-model", 100, 20, null, 1500);

        transactionTemplate.executeWithoutResult(status -> {
            recorder.record(usage);        // 안쪽: 따로 커밋
            status.setRollbackOnly();      // 바깥: 롤백 (S6 저장이 실패한 상황)
        });

        created.add(usage.getId());
        assertThat(usage.getId()).isNotNull();                  // DB가 번호를 붙였다
        LlmUsage saved = repository.findById(usage.getId()).orElseThrow();
        assertThat(saved.getFeature()).isEqualTo(LlmFeature.LH_STRUCTURING);
        assertThat(saved.getInputTokens()).isEqualTo(100);
        assertThat(saved.isSuccess()).isTrue();
    }

    @AfterEach
    void cleanUp() {
        repository.deleteAllById(created);
    }
}
