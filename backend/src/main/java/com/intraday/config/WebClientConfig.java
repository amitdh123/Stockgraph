package com.intraday.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    public static final String BROWSER_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko)"
                    + " Chrome/122.0.0.0 Safari/537.36";

    @Bean
    public WebClient yahooWebClient(WebClient.Builder builder) {
        return builder
                .baseUrl("https://query1.finance.yahoo.com")
                .defaultHeader(HttpHeaders.USER_AGENT, BROWSER_USER_AGENT)
                .build();
    }

    @Bean
    public WebClient finnhubWebClient(WebClient.Builder builder) {
        return builder.baseUrl("https://finnhub.io").build();
    }
}
