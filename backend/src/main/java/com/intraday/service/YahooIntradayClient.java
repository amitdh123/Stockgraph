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
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class YahooIntradayClient {

    private static final ZoneId NY = ZoneId.of("America/New_York");
    private static final DateTimeFormatter LABEL = DateTimeFormatter.ofPattern("HH:mm");

    private final WebClient yahooWebClient;
    private final ObjectMapper objectMapper;

    public YahooIntradayClient(
            @Qualifier("yahooWebClient") WebClient yahooWebClient, ObjectMapper objectMapper) {
        this.yahooWebClient = yahooWebClient;
        this.objectMapper = objectMapper;
    }

    public record YahooResult(List<IntradayBar> bars, Optional<String> errorMessage) {}

    public YahooResult fetchFiveMinute(String symbol, java.time.LocalDate date) {
        long p1 = UsMarketDay.epochSecondsOpen(date);
        long p2 = UsMarketDay.epochSecondsClose(date);

        String body =
                yahooWebClient
                        .get()
                        .uri(
                                "/v8/finance/chart/{sym}?period1={p1}&period2={p2}&interval=5m",
                                symbol,
                                p1,
                                p2)
                        .exchangeToMono(
                                response -> {
                                    if (response.statusCode().is2xxSuccessful()) {
                                        return response.bodyToMono(String.class);
                                    }
                                    return response.bodyToMono(String.class)
                                            .defaultIfEmpty("")
                                            .map(
                                                    b ->
                                                            "{\"chart\":{\"result\":null,\"error\":{\"description\":\"HTTP "
                                                                    + response.statusCode()
                                                                    + "\"}}}");
                                })
                        .onErrorResume(
                                e ->
                                        Mono.just(
                                                "{\"chart\":{\"result\":null,\"error\":{\"description\":\""
                                                        + escapeJson(e.getMessage())
                                                        + "\"}}}"))
                        .block();

        if (body == null || body.isBlank()) {
            return new YahooResult(List.of(), Optional.of("Empty response from Yahoo Finance."));
        }

        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode chart = root.path("chart");
            JsonNode err = chart.path("error");
            if (!err.isMissingNode() && err.hasNonNull("description")) {
                return new YahooResult(List.of(), Optional.of(err.get("description").asText()));
            }
            JsonNode result = chart.path("result");
            if (!result.isArray() || result.isEmpty()) {
                return new YahooResult(List.of(), Optional.of("No data for this symbol or date."));
            }
            JsonNode first = result.get(0);
            JsonNode timestamps = first.path("timestamp");
            JsonNode quote = first.path("indicators").path("quote").get(0);
            if (quote == null || quote.isMissingNode()) {
                return new YahooResult(List.of(), Optional.of("Malformed Yahoo response."));
            }
            JsonNode opens = quote.path("open");
            JsonNode highs = quote.path("high");
            JsonNode lows = quote.path("low");
            JsonNode closes = quote.path("close");
            JsonNode volumes = quote.path("volume");

            List<IntradayBar> bars = new ArrayList<>();
            for (int i = 0; i < timestamps.size(); i++) {
                long ts = timestamps.get(i).asLong();
                if (opens.get(i).isNull()
                        || highs.get(i).isNull()
                        || lows.get(i).isNull()
                        || closes.get(i).isNull()) {
                    continue;
                }
                long vol = volumes.get(i).isNull() ? 0L : volumes.get(i).asLong();
                String label =
                        Instant.ofEpochSecond(ts).atZone(NY).toLocalTime().format(LABEL);
                bars.add(
                        new IntradayBar(
                                ts,
                                label,
                                opens.get(i).asDouble(),
                                highs.get(i).asDouble(),
                                lows.get(i).asDouble(),
                                closes.get(i).asDouble(),
                                vol));
            }
            return new YahooResult(bars, Optional.empty());
        } catch (Exception e) {
            return new YahooResult(
                    List.of(), Optional.of("Failed to parse Yahoo response: " + e.getMessage()));
        }
    }

    private static String escapeJson(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
