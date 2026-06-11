package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class BacktestListItemResponse {

    @JsonProperty("backtest_id")
    private Integer backtestId;

    private String time;

    private String sy;

    private String nsy;

    private String hc;

    private String xp;

    @JsonProperty("report_path")
    private String reportPath;

    public BacktestListItemResponse() {
    }

    public BacktestListItemResponse(Integer backtestId, String time, String sy, String nsy, String hc, String xp, String reportPath) {
        this.backtestId = backtestId;
        this.time = time;
        this.sy = sy;
        this.nsy = nsy;
        this.hc = hc;
        this.xp = xp;
        this.reportPath = reportPath;
    }

    public Integer getBacktestId() {
        return backtestId;
    }

    public void setBacktestId(Integer backtestId) {
        this.backtestId = backtestId;
    }

    public String getTime() {
        return time;
    }

    public String getSy() {
        return sy;
    }

    public String getNsy() {
        return nsy;
    }

    public String getHc() {
        return hc;
    }

    public String getXp() {
        return xp;
    }

    public String getReportPath() {
        return reportPath;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public void setSy(String sy) {
        this.sy = sy;
    }

    public void setNsy(String nsy) {
        this.nsy = nsy;
    }

    public void setHc(String hc) {
        this.hc = hc;
    }

    public void setXp(String xp) {
        this.xp = xp;
    }

    public void setReportPath(String reportPath) {
        this.reportPath = reportPath;
    }
}