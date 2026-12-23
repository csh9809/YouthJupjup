package com.youthjupjup.backend.common.llm;

import com.google.genai.Client;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

// 실제 Gemini를 부르는 수동 확인용 테스트. 환경변수에 키가 있을 때만 실행된다 (호출마다 비용 발생)
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "GEMINI_API_KEY", matches = ".+")
class SpringAiLlmClientManualTest {

    record SkyColor(String color, String reason) {}

    @Autowired
    LlmClient llmClient;

    @Autowired
    ConfigurableListableBeanFactory beanFactory;

    @Test
    void 우리가_만든_Gemini_연결_객체가_쓰인다() {
        String[] names = beanFactory.getBeanNamesForType(Client.class);

        assertThat(names).hasSize(1);
        assertThat(beanFactory.getBeanDefinition(names[0]).getFactoryBeanName()).isEqualTo("geminiClientConfig");
    }

    @Test
    void 문장으로_받기() {
        long start = System.currentTimeMillis();
        LlmResult<String> result = llmClient.call(LlmFeature.COUNSELING,
                "너는 짧게 답하는 도우미다.", "맑은 날 하늘은 무슨 색이야? 한 단어로만 답해.", String.class);

        System.out.println("문장 결과: " + result + " (" + (System.currentTimeMillis() - start) + "ms)");
        assertThat(result.isSuccess()).isTrue();
    }

    @Test
    void record로_받기() {
        long start = System.currentTimeMillis();
        LlmResult<SkyColor> result = llmClient.call(LlmFeature.LH_STRUCTURING,
                "너는 질문에 대한 답을 지정된 JSON 형식으로만 준다.", "맑은 날 하늘은 무슨 색이야? 이유는 한 문장으로.", SkyColor.class);

        System.out.println("record 결과: " + result + " (" + (System.currentTimeMillis() - start) + "ms)");
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.value().color()).isNotBlank();
    }
}
