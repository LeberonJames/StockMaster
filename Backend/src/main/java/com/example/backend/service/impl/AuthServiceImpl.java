package com.example.backend.service.impl;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.LoginRequest;
import com.example.backend.dto.RegisterRequest;
import com.example.backend.dto.UserLoginResponse;
import com.example.backend.entity.User;
import com.example.backend.repository.UserRepository;
import com.example.backend.service.AuthService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;

    public AuthServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public ApiResponse<?> register(RegisterRequest request) {
        if (request == null) {
            return ApiResponse.fail("请求参数不能为空");
        }

        String userId = request.getUser();
        String password = request.getPassword();

        if (userId == null || userId.trim().isEmpty()) {
            return ApiResponse.fail("用户名不能为空");
        }

        if (password == null || password.trim().isEmpty()) {
            return ApiResponse.fail("密码不能为空");
        }

        if (userRepository.existsById(userId)) {
            return ApiResponse.fail("用户已存在");
        }

        User user = new User();
        user.setUserId(userId);
        user.setPassword(password);
        user.setRole("USER");

        userRepository.save(user);

        return ApiResponse.success("注册成功");
    }

    @Override
    public ApiResponse<?> login(LoginRequest request) {
        if (request == null) {
            return ApiResponse.fail("请求参数不能为空");
        }

        String userId = request.getUser();
        String password = request.getPassword();

        if (userId == null || userId.trim().isEmpty()) {
            return ApiResponse.fail("用户名不能为空");
        }

        if (password == null || password.trim().isEmpty()) {
            return ApiResponse.fail("密码不能为空");
        }

        Optional<User> optionalUser = userRepository.findById(userId);

        if (optionalUser.isEmpty()) {
            return ApiResponse.fail("用户名或密码错误");
        }

        User user = optionalUser.get();

        if (!user.getPassword().equals(password)) {
            return ApiResponse.fail("用户名或密码错误");
        }

        UserLoginResponse response = new UserLoginResponse(user.getUserId(), user.getUserId(), user.getRole());

        return ApiResponse.success("登录成功", response);
    }
}
