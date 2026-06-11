package com.example.backend.service;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.StrategyCreateRequest;

public interface StrategyService {

    ApiResponse<?> listStrategies(String userId);

    ApiResponse<?> createStrategy(StrategyCreateRequest request);

    ApiResponse<?> deleteStrategy(Integer strategyId);

    ApiResponse<?> getStrategyCode(Integer strategyId);

    ApiResponse<?> saveStrategyCode(Integer strategyId, String code);
}