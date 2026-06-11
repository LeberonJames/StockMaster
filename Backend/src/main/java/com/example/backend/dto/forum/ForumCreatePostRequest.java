package com.example.backend.dto.forum;

public class ForumCreatePostRequest {

    private String userId;
    private Integer strategyId;
    private Integer backtestId;
    private String title;
    private String content;
    private String code;

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Integer getStrategyId() {
        return strategyId;
    }

    public void setStrategyId(Integer strategyId) {
        this.strategyId = strategyId;
    }

    public Integer getBacktestId() {
        return backtestId;
    }

    public void setBacktestId(Integer backtestId) {
        this.backtestId = backtestId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}