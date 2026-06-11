package com.example.backend.service.impl;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.BacktestListItemResponse;
import com.example.backend.dto.BacktestRequest;
import com.example.backend.entity.Backtest;
import com.example.backend.mq.BacktestProducer;
import com.example.backend.mq.BacktestTaskMessage;
import com.example.backend.repository.BacktestRepository;
import com.example.backend.repository.DataInfoRepository;
import com.example.backend.repository.StrategyRepository;
import com.example.backend.service.BacktestService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import java.io.File;
@Service
public class BacktestServiceImpl implements BacktestService {

    private final BacktestRepository backtestRepository;
    private final StrategyRepository strategyRepository;
    private final DataInfoRepository dataInfoRepository;
    private final BacktestProducer backtestProducer;

    public BacktestServiceImpl(BacktestRepository backtestRepository,
                               StrategyRepository strategyRepository,
                               DataInfoRepository dataInfoRepository,
                               BacktestProducer backtestProducer) {
        this.backtestRepository = backtestRepository;
        this.strategyRepository = strategyRepository;
        this.dataInfoRepository = dataInfoRepository;
        this.backtestProducer = backtestProducer;
    }

    @Override
    public ApiResponse<?> submitBacktest(BacktestRequest request) {
        if (request == null) {
            return ApiResponse.fail("请求参数不能为空");
        }

        if (request.getStrategyId() == null) {
            return ApiResponse.fail("策略编号不能为空");
        }

        if (request.getDataId() == null) {
            return ApiResponse.fail("数据编号不能为空");
        }

        if (!strategyRepository.existsById(request.getStrategyId())) {
            return ApiResponse.fail("策略不存在");
        }

        if (!dataInfoRepository.existsById(request.getDataId())) {
            return ApiResponse.fail("数据不存在");
        }

        BacktestTaskMessage message = new BacktestTaskMessage();
        message.setStrategyId(request.getStrategyId());
        message.setDataId(request.getDataId());
        message.setUserId(request.getUserId());
        message.setCode(request.getCode());
        message.setTime(request.getTime());

        backtestProducer.sendBacktestTask(message);

        return ApiResponse.success("回测任务已提交，请稍后查看历史记录");
    }

    @Override
    public ApiResponse<?> listHistory(Integer strategyId) {
        if (strategyId == null) {
            return ApiResponse.fail("策略编号不能为空");
        }

        List<Backtest> list = backtestRepository.findByStrategyIdOrderByBacktestIdDesc(strategyId);

        List<BacktestListItemResponse> result = list.stream()
                .map(item -> new BacktestListItemResponse(
                        item.getBacktestId(),
                        item.getTime(),
                        item.getSy(),
                        item.getNsy(),
                        item.getHc(),
                        item.getXp(),
                        item.getReportPath()
                ))
                .collect(Collectors.toList());

        Map<String, Object> data = new HashMap<>();
        data.put("backtests", result);

        return ApiResponse.success("获取回测历史成功", data);
    }

    @Override
    public ApiResponse<?> deleteBacktest(Integer backtestId) {
        if (backtestId == null) {
            return ApiResponse.fail("回测编号不能为空");
        }

        if (!backtestRepository.existsById(backtestId)) {
            return ApiResponse.fail("回测记录不存在");
        }

        backtestRepository.deleteById(backtestId);

        return ApiResponse.success("删除成功");
    }

    @Override
    public Resource downloadReport(Integer backtestId) {
        if (backtestId == null) {
            return null;
        }

        Backtest backtest = backtestRepository.findById(backtestId).orElse(null);

        if (backtest == null) {
            return null;
        }

        String reportPath = backtest.getReportPath();

        if (reportPath == null || reportPath.trim().isEmpty()) {
            return null;
        }

        File file = new File(reportPath);

        if (!file.exists()) {
            return null;
        }

        return new FileSystemResource(file);
    }

    @Override
    public ApiResponse<?> getBacktestDetail(Integer backtestId) {
        Backtest backtest = backtestRepository.findById(backtestId).orElse(null);
        if (backtest == null) {
            return ApiResponse.fail("回测记录不存在");
        }

        String reportPath = backtest.getReportPath();
        if (reportPath == null || reportPath.isBlank()) {
            return ApiResponse.fail("报告文件不存在");
        }

        try {
            File docxFile = new File(reportPath);
            String baseName = docxFile.getName().replace(".docx", "");
            File parent = docxFile.getParentFile();

            File statFile = new File(parent, baseName + "_stat.csv");
            File orderFile = new File(parent, baseName + "_order.json");
            File chartFile = new File(parent, baseName + "_chart.png");

            java.util.List<java.util.Map<String, Object>> equityCurve = new java.util.ArrayList<>();
            java.util.List<java.util.Map<String, Object>> buyPoints = new java.util.ArrayList<>();
            java.util.List<java.util.Map<String, Object>> sellPoints = new java.util.ArrayList<>();
            java.util.List<Double> profitDist = new java.util.ArrayList<>();
            java.util.List<Integer> holdingDaysDist = new java.util.ArrayList<>();

            if (statFile.exists()) {
                java.util.List<String> lines = java.nio.file.Files.readAllLines(statFile.toPath(), java.nio.charset.StandardCharsets.UTF_8);
                if (lines.size() > 1) {
                    String header = lines.get(0);
                    String[] headers = header.split(",");

                    int dateIndex = 0;
                    int assetIndex = -1;

                    for (int i = 0; i < headers.length; i++) {
                        String h = headers[i].trim().replace("\"", "");
                        if ("date".equalsIgnoreCase(h) || "trade_date".equalsIgnoreCase(h) || i == 0) {
                            dateIndex = i;
                        }
                        if ("assets_value".equalsIgnoreCase(h) || "asset".equalsIgnoreCase(h) || "total_assets".equalsIgnoreCase(h)) {
                            assetIndex = i;
                        }
                    }

                    if (assetIndex >= 0) {
                        for (int i = 1; i < lines.size(); i++) {
                            String line = lines.get(i);
                            if (line == null || line.isBlank()) continue;

                            String[] arr = line.split(",");
                            if (arr.length <= Math.max(dateIndex, assetIndex)) continue;

                            java.util.Map<String, Object> item = new java.util.HashMap<>();
                            item.put("time", arr[dateIndex].replace("\"", "").trim());
                            item.put("asset", Double.parseDouble(arr[assetIndex].replace("\"", "").trim()));
                            equityCurve.add(item);
                        }
                    }
                }
            }

            if (orderFile.exists()) {
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                java.util.List<java.util.Map<String, Object>> orders =
                        mapper.readValue(orderFile, new com.fasterxml.jackson.core.type.TypeReference<java.util.List<java.util.Map<String, Object>>>() {});

                for (java.util.Map<String, Object> order : orders) {
                    String type = textValue(order, "type", "action");
                    String date = textValue(order, "date", "trade_date");
                    String code = textValue(order, "code", "ts_code");
                    Double price = doubleValue(firstValue(order, "price"));

                    java.util.Map<String, Object> point = new java.util.HashMap<>();
                    point.put("time", date);
                    point.put("price", price);
                    point.put("code", code);

                    if ("buy".equalsIgnoreCase(type) || "BUY".equalsIgnoreCase(type)) {
                        buyPoints.add(point);
                    } else if ("sell".equalsIgnoreCase(type) || "SELL".equalsIgnoreCase(type)) {
                        sellPoints.add(point);
                    }

                    boolean hasDealProfit = false;
                    boolean hasDealHoldingDays = false;
                    Object dealLstObj = order.get("deal_lst");
                    if (dealLstObj instanceof java.util.List<?>) {
                        java.util.List<?> dealLst = (java.util.List<?>) dealLstObj;
                        for (Object obj : dealLst) {
                            if (obj instanceof java.util.Map<?, ?> deal) {
                                Object profitObj = firstValue(deal, "profit", "profit_rate");
                                if (profitObj != null) {
                                    profitDist.add(doubleValue(profitObj));
                                    hasDealProfit = true;
                                }

                                Object openDateObj = firstValue(deal, "open_date");
                                Object closeDateObj = firstValue(deal, "close_date");
                                if (openDateObj != null && closeDateObj != null) {
                                    java.time.LocalDate openDate = java.time.LocalDate.parse(String.valueOf(openDateObj).substring(0, 10));
                                    java.time.LocalDate closeDate = java.time.LocalDate.parse(String.valueOf(closeDateObj).substring(0, 10));
                                    holdingDaysDist.add((int) java.time.temporal.ChronoUnit.DAYS.between(openDate, closeDate));
                                    hasDealHoldingDays = true;
                                }
                            }
                        }
                    }

                    Object profitObj = firstValue(order, "profit", "profit_rate");
                    if (!hasDealProfit && profitObj != null) {
                        profitDist.add(doubleValue(profitObj));
                    }

                    Object holdingDaysObj = firstValue(order, "holding_days");
                    if (!hasDealHoldingDays && holdingDaysObj != null) {
                        holdingDaysDist.add((int) Math.round(doubleValue(holdingDaysObj)));
                    }
                }
            }

            java.util.Map<String, Object> summary = new java.util.HashMap<>();
            summary.put("sy", backtest.getSy());
            summary.put("nsy", backtest.getNsy());
            summary.put("hc", backtest.getHc());
            summary.put("xp", backtest.getXp());

            java.util.Map<String, Object> data = new java.util.HashMap<>();
            data.put("summary", summary);
            data.put("equityCurve", equityCurve);
            data.put("buyPoints", buyPoints);
            data.put("sellPoints", sellPoints);
            data.put("profitDist", profitDist);
            data.put("holdingDaysDist", holdingDaysDist);
            data.put("chartPath", chartFile.exists() ? chartFile.getAbsolutePath() : "");

            return ApiResponse.success("获取回测详情成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.fail("解析回测详情失败：" + e.getMessage());
        }
    }

    private Object firstValue(java.util.Map<?, ?> map, String... keys) {
        if (map == null || keys == null) {
            return null;
        }
        for (String key : keys) {
            Object value = map.get(key);
            if (value != null && !"null".equalsIgnoreCase(String.valueOf(value))) {
                return value;
            }
        }
        return null;
    }

    private String textValue(java.util.Map<?, ?> map, String... keys) {
        Object value = firstValue(map, keys);
        return value == null ? "" : String.valueOf(value);
    }

    private double doubleValue(Object value) {
        if (value == null || "null".equalsIgnoreCase(String.valueOf(value))) {
            return 0.0;
        }
        return Double.parseDouble(String.valueOf(value));
    }
}
