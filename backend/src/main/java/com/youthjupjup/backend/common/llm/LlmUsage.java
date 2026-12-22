package com.youthjupjup.backend.common.llm;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

// LLM 호출 기록 한 줄. 만든 뒤에는 바꾸지 않는다 (수정 메서드 없음)
@Entity
@Table(name = "llm_usage")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LlmUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // 번호는 DB가 붙인다
    private Long id;

    @Enumerated(EnumType.STRING)                           // 순번(0, 1, 2)이 아니라 이름으로 저장
    @Column(nullable = false, length = 30)
    private LlmFeature feature;

    @Column(nullable = false, length = 100)
    private String model;

    private Integer inputTokens;     // 응답을 못 받았으면 null
    private Integer outputTokens;

    @Column(nullable = false)
    private boolean success;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private LlmFailure failure;      // 성공이면 null

    @Column(nullable = false)
    private int elapsedMs;

    @Column(nullable = false)
    private Instant calledAt;

    // success는 받지 않고 failure로 정한다. "성공인데 실패 이유가 있음" 같은 기록이 생길 수 없다
    public LlmUsage(LlmFeature feature, String model, Integer inputTokens, Integer outputTokens,
                    LlmFailure failure, int elapsedMs) {
        this.feature = feature;
        this.model = model;
        this.inputTokens = inputTokens;
        this.outputTokens = outputTokens;
        this.success = failure == null;
        this.failure = failure;
        this.elapsedMs = elapsedMs;
        this.calledAt = Instant.now();
    }
}
