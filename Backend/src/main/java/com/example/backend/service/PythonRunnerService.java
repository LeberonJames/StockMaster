package com.example.backend.service;

import com.example.backend.dto.BacktestResult;
import com.example.backend.mq.BacktestTaskMessage;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public interface PythonRunnerService {

    BacktestResult runBacktest(
            BacktestTaskMessage message,
            String strategyCode,
            Consumer<String> logConsumer,
            BiConsumer<Integer, String> progressConsumer
    ) throws Exception;
}
