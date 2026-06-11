package com.example.backend.controller;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.FactorAnalyzeRequest;
import com.example.backend.service.FactorService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/factor")
public class FactorController {

    private final FactorService factorService;

    public FactorController(FactorService factorService) {
        this.factorService = factorService;
    }

    @PostMapping("/analyze")
    public ApiResponse<?> analyze(@RequestBody FactorAnalyzeRequest request) {
        return factorService.analyze(request);
    }
}