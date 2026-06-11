package com.example.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "strategy")
public class Strategy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "strategy_id")
    private Integer strategyId;

    @Column(name = "strategy_name")
    private String strategyName;

    @Column(name = "create_time")
    private String createTime;

    @Column(name = "user_id")
    private String userId;

    @Column(name = "strategy_hash")
    private String strategyHash;

    public Strategy() {
    }

    public Strategy(Integer strategyId, String strategyName, String createTime, String userId, String strategyHash) {
        this.strategyId = strategyId;
        this.strategyName = strategyName;
        this.createTime = createTime;
        this.userId = userId;
        this.strategyHash = strategyHash;
    }

    public Integer getStrategyId() {
        return strategyId;
    }

    public void setStrategyId(Integer strategyId) {
        this.strategyId = strategyId;
    }

    public String getStrategyName() {
        return strategyName;
    }

    public void setStrategyName(String strategyName) {
        this.strategyName = strategyName;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getStrategyHash() {
        return strategyHash;
    }

    public void setStrategyHash(String strategyHash) {
        this.strategyHash = strategyHash;
    }
}