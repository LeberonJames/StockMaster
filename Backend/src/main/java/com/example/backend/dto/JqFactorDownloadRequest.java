package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class JqFactorDownloadRequest {

    @JsonProperty("user_id")
    private String userId;

    @JsonProperty("data_name")
    private String dataName;

    @JsonProperty("stock_pool")
    private String stockPool;

    @JsonProperty("stocks")
    private String stocks;

    @JsonProperty("factors")
    private String factors;

    @JsonProperty("start_date")
    private String startDate;

    @JsonProperty("end_date")
    private String endDate;

    public String getUserId() {
        return userId;
    }

    public String getDataName() {
        return dataName;
    }

    public String getStockPool() {
        return stockPool;
    }

    public String getStocks() {
        return stocks;
    }

    public String getFactors() {
        return factors;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public void setDataName(String dataName) {
        this.dataName = dataName;
    }

    public void setStockPool(String stockPool) {
        this.stockPool = stockPool;
    }

    public void setStocks(String stocks) {
        this.stocks = stocks;
    }

    public void setFactors(String factors) {
        this.factors = factors;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }
}