package com.intraday.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record IntradayResponse(
        String symbol,
        LocalDate date,
        int intervalMinutes,
        String source,
        String message,
        List<IntradayBar> bars) {}
