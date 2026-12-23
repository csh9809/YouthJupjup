package com.youthjupjup.backend.common.llm;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// LLM 사용량을 기록한다. 부르는 쪽 트랜잭션이 롤백돼도 기록은 남도록 항상 따로 커밋한다
// (LLM 비용은 이미 나갔으므로). 새 행 INSERT만 해서 바깥 트랜잭션과 잠금이 겹칠 일이 없다
@Component
@RequiredArgsConstructor
public class LlmUsageRecorder {

    private final LlmUsageRepository repository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(LlmUsage usage) {
        repository.save(usage);
    }
}
