package com.example.backend.controller;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.BacktestRequest;
import com.example.backend.service.BacktestService;
import org.springframework.web.bind.annotation.*;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/backtest")
public class BacktestController {

    private final BacktestService backtestService;

    public BacktestController(BacktestService backtestService) {
        this.backtestService = backtestService;
    }

    @PostMapping
    public ApiResponse<?> submitBacktest(@RequestBody BacktestRequest request) {
        return backtestService.submitBacktest(request);
    }

    @GetMapping("/history")
    public ApiResponse<?> listHistory(@RequestParam("strategy_id") Integer strategyId) {
        return backtestService.listHistory(strategyId);
    }

    @DeleteMapping("/{backtestId}")
    public ApiResponse<?> deleteBacktest(@PathVariable Integer backtestId) {
        return backtestService.deleteBacktest(backtestId);
    }

    @GetMapping("/{backtestId}/report")
    public ResponseEntity<Resource> downloadReport(@PathVariable Integer backtestId) {
        Resource resource = backtestService.downloadReport(backtestId);

        if (resource == null) {
            return ResponseEntity.notFound().build();
        }

        String filename = resource.getFilename();
        String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8);

        MediaType mediaType = MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        );

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + encodedFilename)
                .body(resource);
    }

    @GetMapping("/{backtestId}/detail")
    public ApiResponse<?> getBacktestDetail(@PathVariable Integer backtestId) {
        return backtestService.getBacktestDetail(backtestId);
    }
}