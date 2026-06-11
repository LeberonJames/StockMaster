package com.example.backend.mq;

import com.example.backend.config.RabbitMqConfig;
import com.example.backend.dto.BacktestResult;
import com.example.backend.entity.Backtest;
import com.example.backend.mongo.StrategyCodeDocument;
import com.example.backend.repository.BacktestRepository;
import com.example.backend.repository.StrategyCodeRepository;
import com.example.backend.service.PythonRunnerService;
import com.example.backend.websocket.BacktestWebSocketHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class BacktestConsumer {

    private final BacktestRepository backtestRepository;
    private final StrategyCodeRepository strategyCodeRepository;
    private final PythonRunnerService pythonRunnerService;
    private final BacktestWebSocketHandler webSocketHandler;

    public BacktestConsumer(BacktestRepository backtestRepository,
                            StrategyCodeRepository strategyCodeRepository,
                            PythonRunnerService pythonRunnerService,
                            BacktestWebSocketHandler webSocketHandler) {
        this.backtestRepository = backtestRepository;
        this.strategyCodeRepository = strategyCodeRepository;
        this.pythonRunnerService = pythonRunnerService;
        this.webSocketHandler = webSocketHandler;
    }

    @RabbitListener(queues = RabbitMqConfig.BACKTEST_QUEUE)
    public void handleBacktestTask(BacktestTaskMessage message) {
        System.out.println("收到回测任务：" + message.getStrategyId());

        try {
            webSocketHandler.sendProgress(
                    message.getUserId(),
                    message.getStrategyId(),
                    10,
                    "回测任务已进入队列"
            );

            StrategyCodeDocument codeDocument = strategyCodeRepository
                    .findByStrategyId(message.getStrategyId())
                    .orElse(null);

            String strategyCode;
            if (codeDocument != null
                    && codeDocument.getCode() != null
                    && !codeDocument.getCode().trim().isEmpty()) {
                strategyCode = codeDocument.getCode();
            } else {
                strategyCode = message.getCode();
            }

            if (strategyCode == null || strategyCode.trim().isEmpty()) {
                throw new RuntimeException("策略代码为空");
            }

            webSocketHandler.sendProgress(
                    message.getUserId(),
                    message.getStrategyId(),
                    25,
                    "已读取策略代码"
            );

            webSocketHandler.sendProgress(
                    message.getUserId(),
                    message.getStrategyId(),
                    40,
                    "正在准备 Python 回测环境"
            );

            BacktestResult result = pythonRunnerService.runBacktest(
                    message,
                    strategyCode,
                    line -> webSocketHandler.sendLog(
                            message.getUserId(),
                            message.getStrategyId(),
                            line
                    ),
                    (progress, progressMessage) -> webSocketHandler.sendProgress(
                            message.getUserId(),
                            message.getStrategyId(),
                            progress,
                            progressMessage
                    )
            );

            webSocketHandler.sendProgress(
                    message.getUserId(),
                    message.getStrategyId(),
                    95,
                    "正在保存回测结果"
            );

            Backtest backtest = new Backtest();
            backtest.setStrategyId(message.getStrategyId());
            backtest.setDataId(message.getDataId());
            backtest.setTime(message.getTime());
            backtest.setSy(result.getSy());
            backtest.setNsy(result.getNsy());
            backtest.setHc(result.getHc());
            backtest.setXp(result.getXp());
            backtest.setReportPath(result.getReportPath());

            backtestRepository.save(backtest);

            webSocketHandler.sendProgress(
                    message.getUserId(),
                    message.getStrategyId(),
                    100,
                    "回测完成"
            );

            System.out.println("回测任务完成，已写入 backtest 表：" + message.getStrategyId());
            System.out.println("报告路径：" + result.getReportPath());

        } catch (Exception e) {
            e.printStackTrace();

            String errorMessage = e.getMessage();
            if (errorMessage == null || errorMessage.trim().isEmpty()) {
                errorMessage = "回测失败";
            }

            webSocketHandler.sendError(
                    message.getUserId(),
                    message.getStrategyId(),
                    errorMessage
            );

            webSocketHandler.sendProgress(
                    message.getUserId(),
                    message.getStrategyId(),
                    0,
                    "回测失败：" + errorMessage
            );

            System.out.println("回测任务失败：" + message.getStrategyId());
            System.out.println("失败原因：" + errorMessage);
        }
    }
}
