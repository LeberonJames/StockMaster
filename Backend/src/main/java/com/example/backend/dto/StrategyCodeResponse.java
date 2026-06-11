package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class StrategyCodeResponse {

    @JsonProperty("strategy_id")
    private Integer strategyId;

    private String code;

    public StrategyCodeResponse() {
    }

    public StrategyCodeResponse(Integer strategyId, String code) {
        this.strategyId = strategyId;
        this.code = code;
    }

    public Integer getStrategyId() {
        return strategyId;
    }

    public String getCode() {
        return code;
    }

    public void setStrategyId(Integer strategyId) {
        this.strategyId = strategyId;
    }

    public void setCode(String code) {
        this.code = code;
    }
}