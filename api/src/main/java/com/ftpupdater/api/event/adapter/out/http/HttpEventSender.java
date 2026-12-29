package com.ftpupdater.api.event.adapter.out.http;

import com.ftpupdater.api.event.application.port.out.SendEventPort;
import com.ftpupdater.api.event.domain.EventTemplate;
import com.ftpupdater.api.event.domain.SendResult;
import com.ftpupdater.api.event.domain.SendTarget;
import com.ftpupdater.api.event.domain.WaitingEvent;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * [출력 어댑터] 이벤트 하나를 HTTP 로 보냅니다.
 *
 * 안전장치:
 *   - 설정에 적어 둔 서버만 부릅니다. 아무 주소나 되면 이 서버를 거쳐 사내의 다른 시스템을 부를 수 있습니다.
 *   - 다른 주소로 가라는 답(redirect)은 따라가지 않습니다. 따라가면 위의 확인이 소용없어집니다.
 *   - 답의 내용은 읽지 않고 버립니다. 오류 메시지에 주소와 헤더 값도 넣지 않습니다. (인증 키가 들어 있을 수 있음)
 */
@Component
class HttpEventSender implements SendEventPort {

    /** 접속부터 답을 다 받을 때까지 기다리는 시간 */
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final EventProperties properties;
    private final HeaderSecretReader headerSecretReader;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(TIMEOUT)
            .build();

    HttpEventSender(EventProperties properties, HeaderSecretReader headerSecretReader) {
        this.properties = properties;
        this.headerSecretReader = headerSecretReader;
    }

    @Override
    public SendResult send(SendTarget target, WaitingEvent event) throws InterruptedException {
        HttpRequest request;
        try {
            request = createRequest(target, event);
        } catch (IllegalStateException e) {
            return SendResult.failed(e.getMessage()); // 우리가 만든 메시지 (값이 들어 있지 않음)
        } catch (IllegalArgumentException e) {
            return SendResult.failed("보낼 곳의 주소, 헤더, 본문 설정이 잘못됨"); // 자바가 만든 메시지에는 헤더 값이 들어 있을 수 있음
        }

        CompletableFuture<HttpResponse<Void>> answer =
                httpClient.sendAsync(request, HttpResponse.BodyHandlers.discarding());
        try {
            return SendResult.answered(answer.get(TIMEOUT.toSeconds(), TimeUnit.SECONDS).statusCode());
        } catch (TimeoutException e) {
            answer.cancel(true);
            return SendResult.failed(TIMEOUT.toSeconds() + "초 동안 답이 없음");
        } catch (ExecutionException e) {
            return SendResult.failed("부르지 못함: " + e.getCause().getClass().getSimpleName());
        }
    }

    private HttpRequest createRequest(SendTarget target, WaitingEvent event) {
        URI uri = URI.create(EventTemplate.fillUrlEncoded(target.url(), event));
        checkAllowed(uri);

        HttpRequest.Builder request = HttpRequest.newBuilder(uri);
        fillBody(request, target, event);
        for (SendTarget.Header header : target.headers()) {
            String value = header.secret() ? headerSecretReader.decrypt(header.value()) : header.value();
            request.setHeader(header.name(), value);
        }
        request.setHeader("X-Event-Id", event.eventId());
        return request.build();
    }

    private void checkAllowed(URI uri) {
        boolean isHttp = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
        if (!isHttp || uri.getHost() == null) {
            throw new IllegalStateException("http 나 https 주소가 아님");
        }
        if (!properties.allowedHosts().contains(uri.getHost().toLowerCase())) {
            throw new IllegalStateException("허용하지 않은 서버임 (app.event.allowed-hosts 에 없음): " + uri.getHost());
        }
    }

    private static void fillBody(HttpRequest.Builder request, SendTarget target, WaitingEvent event) {
        switch (target.bodyType()) {
            case NONE -> request.method(target.httpMethod(), HttpRequest.BodyPublishers.noBody());
            case JSON -> {
                request.setHeader("Content-Type", "application/json; charset=utf-8");
                request.method(target.httpMethod(),
                        HttpRequest.BodyPublishers.ofString(EventTemplate.fillJson(target.bodyTemplate(), event)));
            }
            case FORM -> {
                request.setHeader("Content-Type", "application/x-www-form-urlencoded; charset=utf-8");
                request.method(target.httpMethod(),
                        HttpRequest.BodyPublishers.ofString(EventTemplate.fillUrlEncoded(target.bodyTemplate(), event)));
            }
        }
    }
}
