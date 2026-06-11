package com.example.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "`user`")
public class User {

    @Id
    @Column(name = "user_id")
    private String userId;

    @Column(name = "password")
    private String password;

    @Column(name = "role")
    private String role = "USER";

    public User() {
    }

    public User(String userId, String password) {
        this.userId = userId;
        this.password = password;
        this.role = "USER";
    }

    @PrePersist
    public void prePersist() {
        if (role == null || role.trim().isEmpty()) {
            role = "USER";
        }
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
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
