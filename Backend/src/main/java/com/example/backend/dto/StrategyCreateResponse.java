package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class StrategyCreateResponse {

    @JsonProperty("strategy_id")
    private Integer strategyId;

    public StrategyCreateResponse() {
    }

    public StrategyCreateResponse(Integer strategyId) {
        this.strategyId = strategyId;
    }

    public Integer getStrategyId() {
        return strategyId;
    }

    public void setStrategyId(Integer strategyId) {
        this.strategyId = strategyId;
    }
}