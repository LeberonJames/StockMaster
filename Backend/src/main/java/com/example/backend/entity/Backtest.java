package com.example.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "backtest")
public class Backtest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "backtest_id")
    private Integer backtestId;

    @Column(name = "strategy_id")
    private Integer strategyId;

    @Column(name = "time")
    private String time;

    @Column(name = "data_id")
    private Integer dataId;

    @Column(name = "sy")
    private String sy;

    @Column(name = "nsy")
    private String nsy;

    @Column(name = "hc")
    private String hc;

    @Column(name = "xp")
    private String xp;

    @Column(name = "report_path")
    private String reportPath;

    public Integer getBacktestId() {
        return backtestId;
    }

    public void setBacktestId(Integer backtestId) {
        this.backtestId = backtestId;
    }

    public Integer getStrategyId() {
        return strategyId;
    }

    public void setStrategyId(Integer strategyId) {
        this.strategyId = strategyId;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }


    public Integer getDataId() {
        return dataId;
    }

    public void setDataId(Integer dataId) {
        this.dataId = dataId;
    }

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
}