package com.example.backend.dto;

public class BacktestResult {

    private String sy;
    private String nsy;
    private String hc;
    private String xp;
    private String reportPath;
    private String chartImagePath;
    private String rawOutput;

    public String getSy() {
        return sy;
    }

    public void setSy(String sy) {
        this.sy = sy;
    }

    public String getNsy() {
        return nsy;
    }

    public void setNsy(String nsy) {
        this.nsy = nsy;
    }

    public String getHc() {
        return hc;
    }

    public void setHc(String hc) {
        this.hc = hc;
    }

    public String getXp() {
        return xp;
    }

    public void setXp(String xp) {
        this.xp = xp;
    }

    public String getReportPath() {
        return reportPath;
    }

    public void setReportPath(String reportPath) {
        this.reportPath = reportPath;
    }

    public String getChartImagePath() {
        return chartImagePath;
    }

    public void setChartImagePath(String chartImagePath) {
        this.chartImagePath = chartImagePath;
    }

    public String getRawOutput() {
        return rawOutput;
    }

    public void setRawOutput(String rawOutput) {
        this.rawOutput = rawOutput;
    }
}