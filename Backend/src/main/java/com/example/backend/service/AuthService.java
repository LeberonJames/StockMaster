package com.example.backend.service;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.LoginRequest;
import com.example.backend.dto.RegisterRequest;

public interface AuthService {

    ApiResponse<?> register(RegisterRequest request);

    ApiResponse<?> login(LoginRequest request);
}