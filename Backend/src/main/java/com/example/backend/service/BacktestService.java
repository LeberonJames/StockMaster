package com.example.backend.service;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.BacktestRequest;
import org.springframework.core.io.Resource;

public interface BacktestService {

    ApiResponse<?> submitBacktest(BacktestRequest request);

    ApiResponse<?> listHistory(Integer strategyId);

    ApiResponse<?> deleteBacktest(Integer backtestId);

    Resource downloadReport(Integer backtestId);

    ApiResponse<?> getBacktestDetail(Integer backtestId);
}