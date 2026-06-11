package com.example.backend.dto;

public class StrategyCodeRequest {

    private String code;

    public StrategyCodeRequest() {
    }

    public StrategyCodeRequest(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}