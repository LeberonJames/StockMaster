package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class StrategyCreateRequest {

    @JsonProperty("user_id")
    private String userId;

    @JsonProperty("strategy_name")
    private String strategyName;

    @JsonProperty("create_time")
    private String createTime;

    public StrategyCreateRequest() {
    }

    public String getUserId() {
        return userId;
    }

    public String getStrategyName() {
        return strategyName;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public void setStrategyName(String strategyName) {
        this.strategyName = strategyName;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }
}