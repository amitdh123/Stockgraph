package com.intraday.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intraday.dto.IntradayBar;
import com.intraday.util.UsMarketDay;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class FinnhubIntradayClient {

    private static final ZoneId NY = ZoneId.of("America/New_York");
    private static final DateTimeFormatter LABEL = DateTimeFormatter.ofPattern("HH:mm");

    private final WebClient finnhubWebClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;

    public FinnhubIntradayClient(
            @Qualifier("finnhubWebClient") WebClient finnhubWebClient,
            ObjectMapper objectMapper,
            @Value("${finnhub.api.key:}") String apiKey) {
        this.finnhubWebClient = finnhubWebClient;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    public record FinnhubResult(List<IntradayBar> bars, Optional<String> errorMessage) {}

    public FinnhubResult fetchFiveMinute(String symbol, java.time.LocalDate date) {
        if (!isConfigured()) {
            return new FinnhubResult(List.of(), Optional.of("Finnhub API key not configured."));
        }
        long from = UsMarketDay.epochSecondsOpen(date);
        long to = UsMarketDay.epochSecondsClose(date);

        String body =
                finnhubWebClient
                        .get()
                        .uri(
                                uri ->
                                        uri.path("/api/v1/stock/candle")
                                                .queryParam("symbol", symbol)
                                                .queryParam("resolution", "5")
                                                .queryParam("from", from)
                                                .queryParam("to", to)
                                                .queryParam("token", apiKey)
                                                .build())
                        .retrieve()
                        .bodyToMono(String.class)
                        .onErrorResume(
                                e ->
                                        Mono.just(
                                                "{\"s\":\"error\",\"error\":\""
                                                        + escapeJson(e.getMessage())
                                                        + "\"}"))
                        .block();

        if (body == null || body.isBlank()) {
            return new FinnhubResult(List.of(), Optional.of("Empty Finnhub response."));
        }

        try {
            JsonNode root = objectMapper.readTree(body);
            String status = root.path("s").asText("");
            if ("no_data".equals(status)) {
                return new FinnhubResult(List.of(), Optional.empty());
            }
            if (!"ok".equals(status)) {
                String err = root.path("error").asText("Finnhub error: " + status);
                return new FinnhubResult(List.of(), Optional.of(err));
            }
            JsonNode t = root.path("t");
            JsonNode o = root.path("o");
            JsonNode h = root.path("h");
            JsonNode l = root.path("l");
            JsonNode c = root.path("c");
            JsonNode v = root.path("v");

            List<IntradayBar> bars = new ArrayList<>();
            for (int i = 0; i < t.size(); i++) {
                long ts = t.get(i).asLong();
                String label =
                        Instant.ofEpochSecond(ts).atZone(NY).toLocalTime().format(LABEL);
                long vol = v.size() > i && !v.get(i).isNull() ? v.get(i).asLong() : 0L;
                bars.add(
                        new IntradayBar(
                                ts,
                                label,
                                o.get(i).asDouble(),
                                h.get(i).asDouble(),
                                l.get(i).asDouble(),
                                c.get(i).asDouble(),
                                vol));
            }
            return new FinnhubResult(bars, Optional.empty());
        } catch (Exception e) {
            return new FinnhubResult(
                    List.of(), Optional.of("Failed to parse Finnhub response: " + e.getMessage()));
        }
    }

    private static String escapeJson(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
