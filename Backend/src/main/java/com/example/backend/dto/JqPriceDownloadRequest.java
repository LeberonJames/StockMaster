package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class JqPriceDownloadRequest {

    @JsonProperty("user_id")
    private String userId;

    @JsonProperty("data_name")
    private String dataName;

    @JsonProperty("ts_code")
    private String tsCode;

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

    public String getTsCode() {
        return tsCode;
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

    public void setTsCode(String tsCode) {
        this.tsCode = tsCode;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }
}