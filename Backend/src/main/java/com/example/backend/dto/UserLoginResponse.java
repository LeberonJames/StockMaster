package com.example.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class UserLoginResponse {

    @JsonProperty("user_id")
    private String userId;

    @JsonProperty("user_name")
    private String userName;

    private String role;

    public UserLoginResponse() {
    }

    public UserLoginResponse(String userId, String userName) {
        this(userId, userName, "USER");
    }

    public UserLoginResponse(String userId, String userName, String role) {
        this.userId = userId;
        this.userName = userName;
        this.role = role;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getRole() {
        if (role == null || role.trim().isEmpty()) {
            return "USER";
        }
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
