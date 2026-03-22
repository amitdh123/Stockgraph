package com.intraday.web;

import com.intraday.dto.IntradayResponse;
import com.intraday.service.IntradayService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Validated
public class IntradayController {

    private final IntradayService intradayService;

    public IntradayController(IntradayService intradayService) {
        this.intradayService = intradayService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @GetMapping("/intraday")
    public ResponseEntity<IntradayResponse> intraday(
            @RequestParam
                    @NotBlank
                    @Size(max = 32)
                    @Pattern(regexp = "^[A-Za-z0-9.\\-]+$", message = "Invalid symbol")
                    String symbol,
            @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        IntradayResponse body = intradayService.load(symbol, date);
        return ResponseEntity.ok(body);
    }
}
