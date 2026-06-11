package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class FactorAnalyzeRequest {

    @JsonProperty("factor_categories")
    private List<String> factorCategories;

    @JsonProperty("stock_pool")
    private String stockPool;

    @JsonProperty("period")
    private String period;

    @JsonProperty("portfolio_type")
    private String portfolioType;

    @JsonProperty("fee_type")
    private String feeType;

    @JsonProperty("filter_paused")
    private Boolean filterPaused;

    @JsonProperty("filter_limit")
    private Boolean filterLimit;

    public List<String> getFactorCategories() {
        return factorCategories;
    }

    public String getStockPool() {
        return stockPool;
    }

    public String getPeriod() {
        return period;
    }

    public String getPortfolioType() {
        return portfolioType;
    }

    public String getFeeType() {
        return feeType;
    }

    public Boolean getFilterPaused() {
        return filterPaused;
    }

    public Boolean getFilterLimit() {
        return filterLimit;
    }

    public void setFactorCategories(List<String> factorCategories) {
        this.factorCategories = factorCategories;
    }

    public void setStockPool(String stockPool) {
        this.stockPool = stockPool;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public void setPortfolioType(String portfolioType) {
        this.portfolioType = portfolioType;
    }

    public void setFeeType(String feeType) {
        this.feeType = feeType;
    }

    public void setFilterPaused(Boolean filterPaused) {
        this.filterPaused = filterPaused;
    }

    public void setFilterLimit(Boolean filterLimit) {
        this.filterLimit = filterLimit;
    }
}