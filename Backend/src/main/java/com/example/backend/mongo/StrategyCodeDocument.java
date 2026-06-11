package com.example.backend.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "strategy_code")
public class StrategyCodeDocument {

    @Id
    private String id;

    @Field("StrategyId")
    private Integer strategyId;

    @Field("Code")
    private String code;

    public StrategyCodeDocument() {
    }

    public StrategyCodeDocument(Integer strategyId, String code) {
        this.strategyId = strategyId;
        this.code = code;
    }

    public String getId() {
        return id;
    }

    public Integer getStrategyId() {
        return strategyId;
    }

    public String getCode() {
        return code;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setStrategyId(Integer strategyId) {
        this.strategyId = strategyId;
    }

    public void setCode(String code) {
        this.code = code;
    }
}