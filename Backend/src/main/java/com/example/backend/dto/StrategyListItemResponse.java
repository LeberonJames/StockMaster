package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class StrategyListItemResponse {

    @JsonProperty("strategy_id")
    private Integer strategyId;

    private String name;

    @JsonProperty("create_time")
    private String createTime;

    @JsonProperty("last_modify_time")
    private String lastModifyTime;

    private Integer times;

    public StrategyListItemResponse() {
    }

    public StrategyListItemResponse(Integer strategyId, String name, String createTime, String lastModifyTime, Integer times) {
        this.strategyId = strategyId;
        this.name = name;
        this.createTime = createTime;
        this.lastModifyTime = lastModifyTime;
        this.times = times;
    }

    public Integer getStrategyId() {
        return strategyId;
    }

    public void setStrategyId(Integer strategyId) {
        this.strategyId = strategyId;
    }

    public String getName() {
        return name;
    }

    public String getCreateTime() {
        return createTime;
    }

    public String getLastModifyTime() {
        return lastModifyTime;
    }

    public Integer getTimes() {
        return times;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public void setLastModifyTime(String lastModifyTime) {
        this.lastModifyTime = lastModifyTime;
    }

    public void setTimes(Integer times) {
        this.times = times;
    }
}