package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class BacktestRequest {

    @JsonProperty("strategy_id")
    private Integer strategyId;

    @JsonProperty("data_id")
    private Integer dataId;

    @JsonProperty("user_id")
    private String userId;

    private String code;

    private String time;

    public Integer getStrategyId() {
        return strategyId;
    }

    public void setStrategyId(Integer strategyId) {
        this.strategyId = strategyId;
    }

    public Integer getDataId() {
        return dataId;
    }

    public void setDataId(Integer dataId) {
        this.dataId = dataId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }


    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }
}