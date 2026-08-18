package learning.logistics;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class InfraiLogsClient {
    private final InfraiConfig config;
    private final HttpClient http;

    public InfraiLogsClient(InfraiConfig config) {
        this(config, HttpClient.newBuilder().connectTimeout(config.requestTimeout()).build());
    }

    InfraiLogsClient(InfraiConfig config, HttpClient http) {
        this.config = config;
        this.http = http;
    }

    public String ingest(Map<String, Object> event, String idempotencyKey) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("entries", List.of(event));
        request.put("idempotency_key", idempotencyKey);
        return call("POST", "/v1/logs/ingest", Json.encode(request));
    }

    public String search(String query) {
        String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
        return call("GET", "/v1/logs/search?q=" + encoded, null);
    }

    private String call(String method, String path, String body) {
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(config.baseUri().resolve(path))
                    .timeout(config.requestTimeout())
                    .header("Authorization", "Bearer " + config.apiKey())
                    .header("Accept", "application/json");
            if (body == null) builder.method(method, HttpRequest.BodyPublishers.noBody());
            else builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body));

            HttpResponse<String> response;
            try {
                response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            } catch (IOException e) {
                throw new IllegalStateException("Could not reach the logging service", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Log request interrupted", e);
            }

            String envelope = response.body();
            boolean accepted = Json.booleanField(envelope, "ok");
            if (response.statusCode() == 429) {
                pause(backoff(response, attempt));
                continue;
            }
            if (response.statusCode() >= 500) {
                throw new IllegalStateException("Logging transport returned status " + response.statusCode());
            }
            if (!accepted) {
                throw new InfraiException(
                        Json.stringField(envelope, "code", "REQUEST_REJECTED"),
                        Json.stringField(envelope, "message", "Infrai rejected the request"),
                        response.statusCode());
            }
            return envelope;
        }
        throw new IllegalStateException("Log request retry budget exhausted");
    }

    private static Duration backoff(HttpResponse<?> response, int attempt) {
        return response.headers().firstValue("Retry-After")
                .map(value -> Duration.ofSeconds(Long.parseLong(value)))
                .orElse(Duration.ofMillis(250L * (1L << attempt)));
    }

    private static void pause(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Retry interrupted", e);
        }
    }
}
