package com.example.backend.service;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.FactorAnalyzeRequest;

public interface FactorService {

    ApiResponse<?> analyze(FactorAnalyzeRequest request);
}