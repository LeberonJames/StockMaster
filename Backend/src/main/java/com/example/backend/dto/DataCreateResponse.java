package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class DataCreateResponse {

    @JsonProperty("data_id")
    private Integer dataId;

    public DataCreateResponse() {
    }

    public DataCreateResponse(Integer dataId) {
        this.dataId = dataId;
    }

    public Integer getDataId() {
        return dataId;
    }

    public void setDataId(Integer dataId) {
        this.dataId = dataId;
    }
}