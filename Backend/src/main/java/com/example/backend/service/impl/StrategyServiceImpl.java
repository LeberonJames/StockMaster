package com.example.backend.service.impl;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.StrategyCreateRequest;
import com.example.backend.dto.StrategyCreateResponse;
import com.example.backend.dto.StrategyListItemResponse;
import com.example.backend.entity.Strategy;
import com.example.backend.repository.BacktestRepository;
import com.example.backend.repository.StrategyRepository;
import com.example.backend.service.StrategyService;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.example.backend.dto.StrategyCodeResponse;
import com.example.backend.mongo.StrategyCodeDocument;
import com.example.backend.repository.StrategyCodeRepository;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StrategyServiceImpl implements StrategyService {

    private final StrategyRepository strategyRepository;
    private final StrategyCodeRepository strategyCodeRepository;
    private final BacktestRepository backtestRepository;

    public StrategyServiceImpl(StrategyRepository strategyRepository,
                               StrategyCodeRepository strategyCodeRepository,
                               BacktestRepository backtestRepository, BacktestRepository backtestRepository1) {
        this.strategyRepository = strategyRepository;
        this.strategyCodeRepository = strategyCodeRepository;
        this.backtestRepository = backtestRepository;
    }

    @Override
    public ApiResponse<?> listStrategies(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return ApiResponse.fail("用户编号不能为空");
        }

        List<Strategy> strategies = strategyRepository.findByUserIdOrderByStrategyIdDesc(userId);

        List<StrategyListItemResponse> result = strategies.stream()
                .map(strategy -> {
                    int times = (int) backtestRepository.countByStrategyId(strategy.getStrategyId());

                    return new StrategyListItemResponse(
                            strategy.getStrategyId(),
                            strategy.getStrategyName(),
                            strategy.getCreateTime(),
                            strategy.getCreateTime(),
                            times
                    );
                })
                .collect(Collectors.toList());

        Map<String, Object> data = new HashMap<>();
        data.put("strategys", result);

        return ApiResponse.success("获取策略列表成功", data);
    }

    @Override
    public ApiResponse<?> createStrategy(StrategyCreateRequest request) {
        if (request == null) {
            return ApiResponse.fail("请求参数不能为空");
        }

        if (request.getUserId() == null || request.getUserId().trim().isEmpty()) {
            return ApiResponse.fail("用户编号不能为空");
        }

        if (request.getStrategyName() == null || request.getStrategyName().trim().isEmpty()) {
            return ApiResponse.fail("策略名称不能为空");
        }

        Strategy strategy = new Strategy();
        strategy.setUserId(request.getUserId());
        strategy.setStrategyName(request.getStrategyName());
        strategy.setCreateTime(request.getCreateTime());
        strategy.setStrategyHash(md5(request.getUserId() + request.getStrategyName() + request.getCreateTime()));

        Strategy saved = strategyRepository.save(strategy);

        return ApiResponse.success("创建策略成功", new StrategyCreateResponse(saved.getStrategyId()));
    }

    @Override
    @Transactional
    public ApiResponse<?> deleteStrategy(Integer strategyId) {
        if (strategyId == null) {
            return ApiResponse.fail("策略编号不能为空");
        }

        if (!strategyRepository.existsById(strategyId)) {
            return ApiResponse.fail("策略不存在");
        }

        backtestRepository.deleteByStrategyId(strategyId);
        strategyCodeRepository.deleteByStrategyId(strategyId);
        strategyRepository.deleteById(strategyId);

        return ApiResponse.success("删除成功");
    }

    private String md5(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(text.getBytes());
            StringBuilder sb = new StringBuilder();

            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }

            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(System.currentTimeMillis());
        }
    }

    @Override
    public ApiResponse<?> getStrategyCode(Integer strategyId) {
        if (strategyId == null) {
            return ApiResponse.fail("策略编号不能为空");
        }

        if (!strategyRepository.existsById(strategyId)) {
            return ApiResponse.fail("策略不存在");
        }

        StrategyCodeDocument document = strategyCodeRepository.findByStrategyId(strategyId)
                .orElse(new StrategyCodeDocument(strategyId, ""));

        StrategyCodeResponse response = new StrategyCodeResponse(strategyId, document.getCode());

        return ApiResponse.success("获取策略代码成功", response);
    }

    @Override
    public ApiResponse<?> saveStrategyCode(Integer strategyId, String code) {
        if (strategyId == null) {
            return ApiResponse.fail("策略编号不能为空");
        }

        if (!strategyRepository.existsById(strategyId)) {
            return ApiResponse.fail("策略不存在");
        }

        StrategyCodeDocument document = strategyCodeRepository.findByStrategyId(strategyId)
                .orElse(new StrategyCodeDocument());

        document.setStrategyId(strategyId);
        document.setCode(code == null ? "" : code);

        strategyCodeRepository.save(document);

        return ApiResponse.success("保存策略代码成功");
    }
}