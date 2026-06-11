package com.example.backend.controller;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.StrategyCreateRequest;
import com.example.backend.service.StrategyService;
import org.springframework.web.bind.annotation.*;
import com.example.backend.dto.StrategyCodeRequest;

@RestController
@RequestMapping("/api/strategies")
public class StrategyController {

    private final StrategyService strategyService;

    public StrategyController(StrategyService strategyService) {
        this.strategyService = strategyService;
    }

    @GetMapping
    public ApiResponse<?> listStrategies(@RequestParam("user_id") String userId) {
        return strategyService.listStrategies(userId);
    }

    @PostMapping
    public ApiResponse<?> createStrategy(@RequestBody StrategyCreateRequest request) {
        return strategyService.createStrategy(request);
    }

    @DeleteMapping("/{strategyId}")
    public ApiResponse<?> deleteStrategy(@PathVariable Integer strategyId) {
        return strategyService.deleteStrategy(strategyId);
    }

    @GetMapping("/{strategyId}/code")
    public ApiResponse<?> getStrategyCode(@PathVariable Integer strategyId) {
        return strategyService.getStrategyCode(strategyId);
    }

    @PutMapping("/{strategyId}/code")
    public ApiResponse<?> saveStrategyCode(@PathVariable Integer strategyId,
                                           @RequestBody StrategyCodeRequest request) {
        return strategyService.saveStrategyCode(strategyId, request.getCode());
    }
}