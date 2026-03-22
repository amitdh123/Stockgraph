package com.intraday.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record IntradayBar(
        long timeUtcEpochSeconds,
        String timeLabelEt,
        double open,
        double high,
        double low,
        double close,
        long volume) {}
