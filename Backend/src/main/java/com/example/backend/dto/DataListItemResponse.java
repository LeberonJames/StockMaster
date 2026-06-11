package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class DataListItemResponse {

    @JsonProperty("data_id")
    private Integer dataId;

    @JsonProperty("data_name")
    private String dataName;

    @JsonProperty("data_type")
    private Integer dataType;

    @JsonProperty("start_time")
    private String startTime;

    @JsonProperty("end_time")
    private String endTime;

    @JsonProperty("data_source")
    private String dataSource;

    @JsonProperty("ts_code")
    private String tsCode;

    @JsonProperty("file_name")
    private String fileName;

    @JsonProperty("create_time")
    private String createTime;

    public DataListItemResponse() {
    }

    public DataListItemResponse(Integer dataId, String dataName, Integer dataType, String startTime, String endTime) {
        this.dataId = dataId;
        this.dataName = dataName;
        this.dataType = dataType;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public Integer getDataId() {
        return dataId;
    }

    public String getDataName() {
        return dataName;
    }

    public Integer getDataType() {
        return dataType;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setDataId(Integer dataId) {
        this.dataId = dataId;
    }

    public void setDataName(String dataName) {
        this.dataName = dataName;
    }

    public void setDataType(Integer dataType) {
        this.dataType = dataType;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public String getDataSource() {
        return dataSource;
    }

    public void setDataSource(String dataSource) {
        this.dataSource = dataSource;
    }

    public String getTsCode() {
        return tsCode;
    }

    public void setTsCode(String tsCode) {
        this.tsCode = tsCode;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }
}