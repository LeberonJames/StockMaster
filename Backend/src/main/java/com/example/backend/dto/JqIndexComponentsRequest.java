package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class JqIndexComponentsRequest {

    @JsonProperty("user_id")
    private String userId;

    @JsonProperty("data_name")
    private String dataName;

    @JsonProperty("index_code")
    private String indexCode;

    @JsonProperty("date")
    private String date;

    public String getUserId() {
        return userId;
    }

    public String getDataName() {
        return dataName;
    }

    public String getIndexCode() {
        return indexCode;
    }

    public String getDate() {
        return date;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public void setDataName(String dataName) {
        this.dataName = dataName;
    }

    public void setIndexCode(String indexCode) {
        this.indexCode = indexCode;
    }

    public void setDate(String date) {
        this.date = date;
    }
}