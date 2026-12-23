package com.youthjupjup.backend.housing.client;

import com.youthjupjup.backend.housing.config.LhApiProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.http.client.autoconfigure.HttpClientAutoConfiguration;
import org.springframework.boot.http.client.autoconfigure.imperative.ImperativeHttpClientAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.net.ServerSocket;
import java.net.Socket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// LhNoticeClient가 공통 제한 시간(spring.http.clients)을 따르는지 확인한다.
// 클라이언트 안에서 requestFactory를 따로 지정하면 공통 설정이 무시되므로, 그걸 다시 넣으면 이 테스트가 실패한다.
// DB 없이 HTTP 클라이언트 관련 자동 설정만 띄운다
class LhNoticeClientTimeoutTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(HttpClientAutoConfiguration.class,
                    ImperativeHttpClientAutoConfiguration.class, RestClientAutoConfiguration.class))
            .withBean(LhApiProperties.class, () -> new LhApiProperties("test-key"))
            .withBean(LhNoticeClient.class);

    @Test
    void 공통_응답_제한_시간이_지나면_요청을_끊는다() {
        runner.withPropertyValues("spring.http.clients.read-timeout=1s").run(context -> {
            // 연결은 받아 주지만 아무 응답도 하지 않는 로컬 서버
            try (ServerSocket server = new ServerSocket(0)) {
                Thread silent = new Thread(() -> {
                    try (Socket ignored = server.accept()) {
                        Thread.sleep(30_000);
                    } catch (Exception ignored) {
                    }
                });
                silent.setDaemon(true);
                silent.start();

                RestClient restClient = (RestClient) ReflectionTestUtils.getField(
                        context.getBean(LhNoticeClient.class), "restClient");
                String url = "http://127.0.0.1:" + server.getLocalPort() + "/";   // 전체 주소라 baseUrl 대신 쓰인다

                long start = System.nanoTime();
                assertThatThrownBy(() -> restClient.get().uri(url).retrieve().body(String.class))
                        .isInstanceOf(ResourceAccessException.class);
                long elapsedMs = (System.nanoTime() - start) / 1_000_000;

                assertThat(elapsedMs).isLessThan(10_000);   // 따로 지정한 30초가 아니라 공통 설정 1초로 끊겨야 한다
            }
        });
    }
}
