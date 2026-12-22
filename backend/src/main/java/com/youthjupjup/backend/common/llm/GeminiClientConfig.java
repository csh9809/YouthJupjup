package com.youthjupjup.backend.common.llm;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

// Spring AI가 만드는 Gemini 연결 객체에는 타임아웃이 없어서 직접 만든다.
// 이 빈이 있으면 Spring AI는 자기 것을 만들지 않고 이걸 쓴다 (@ConditionalOnMissingBean)
@Configuration(proxyBeanMethods = false)   // 빈 메서드끼리 서로 부르지 않으니 프록시가 필요 없다
public class GeminiClientConfig {

    @Bean
    public Client googleGenAiClient(@Value("${spring.ai.google.genai.api-key}") String apiKey,
                                    @Value("${youthjupjup.llm.timeout}") Duration timeout) {
        return Client.builder()
                .apiKey(apiKey)
                .httpOptions(HttpOptions.builder()
                        .timeout((int) timeout.toMillis())   // 밀리초 단위
                        .retryOptions(HttpRetryOptions.builder()
                                .attempts(1)                 // 라이브러리 자체 재시도 끔. 실패는 빈 결과로 바로 넘긴다
                                .build())
                        .build())
                .build();
    }
}
