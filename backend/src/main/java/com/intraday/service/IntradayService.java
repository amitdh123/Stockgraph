package com.intraday.service;

import com.intraday.dto.IntradayResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class IntradayService {

    private static final int INTERVAL = 5;

    private final YahooIntradayClient yahoo;
    private final FinnhubIntradayClient finnhub;

    public IntradayService(YahooIntradayClient yahoo, FinnhubIntradayClient finnhub) {
        this.yahoo = yahoo;
        this.finnhub = finnhub;
    }

    public IntradayResponse load(String rawSymbol, LocalDate date) {
        String symbol = normalizeSymbol(rawSymbol);

        YahooIntradayClient.YahooResult y = yahoo.fetchFiveMinute(symbol, date);
        if (!y.bars().isEmpty()) {
            return new IntradayResponse(symbol, date, INTERVAL, "yahoo", null, y.bars());
        }

        if (finnhub.isConfigured()) {
            FinnhubIntradayClient.FinnhubResult f = finnhub.fetchFiveMinute(symbol, date);
            if (!f.bars().isEmpty()) {
                String note =
                        y.errorMessage()
                                .map(msg -> "Yahoo: " + msg + " Used Finnhub for this request.")
                                .orElse("Loaded via Finnhub.");
                return new IntradayResponse(symbol, date, INTERVAL, "finnhub", note, f.bars());
            }
            if (f.errorMessage().isPresent()) {
                String combined =
                        y.errorMessage().orElse("Yahoo returned no bars.") + " " + f.errorMessage().get();
                return empty(symbol, date, combined.trim());
            }
        }

        String msg =
                y.errorMessage()
                        .orElse(
                                "No 5-minute bars for this session (weekend/holiday or no trades).");
        if (finnhub.isConfigured()) {
            msg +=
                    " Check symbol is US-listed and Finnhub limits; FINNHUB_API_KEY is set but"
                            + " returned no candles.";
        } else {
            msg +=
                    " Yahoo 5m data is usually limited to about the last 60 calendar days. For"
                            + " older US sessions, set FINNHUB_API_KEY (free tier at finnhub.io).";
        }
        return new IntradayResponse(symbol, date, INTERVAL, "none", msg, List.of());
    }

    private static IntradayResponse empty(String symbol, LocalDate date, String message) {
        return new IntradayResponse(symbol, date, INTERVAL, "none", message, List.of());
    }

    private static String normalizeSymbol(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toUpperCase();
    }
}
