package com.example.backend.service.impl;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.FactorAnalyzeRequest;
import com.example.backend.service.FactorService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Service
public class FactorServiceImpl implements FactorService {

    @Value("${app.python.executable}")
    private String pythonExecutable;

    @Value("${app.python.work-dir}")
    private String pythonWorkDir;

    @Value("${app.python.jq-script}")
    private String jqScript;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String extractLastJsonLine(String output) {
        if (output == null || output.trim().isEmpty()) {
            throw new RuntimeException("Python 没有返回内容");
        }

        String[] lines = output.split("\\R");

        for (int i = lines.length - 1; i >= 0; i--) {
            String line = lines[i].trim();
            if (line.startsWith("{") && line.endsWith("}")) {
                return line;
            }
        }

        throw new RuntimeException("Python 返回内容中没有找到 JSON：" + output);
    }

    @Override
    public ApiResponse<?> analyze(FactorAnalyzeRequest request) {
        try {
            String requestJson = objectMapper.writeValueAsString(request);

            String requestBase64 = java.util.Base64.getEncoder()
                    .encodeToString(requestJson.getBytes(StandardCharsets.UTF_8));

            ProcessBuilder pb = new ProcessBuilder(
                    pythonExecutable,
                    jqScript,
                    "analyze",
                    "--request-base64",
                    requestBase64
            );

            pb.directory(new File(pythonWorkDir));
            pb.redirectErrorStream(true);

            Process process = pb.start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int exitCode = process.waitFor();

            if (exitCode != 0) {
                return ApiResponse.fail("因子看板分析失败：" + output);
            }

            String jsonLine = extractLastJsonLine(output);

            Map<String, Object> result = objectMapper.readValue(jsonLine, HashMap.class);
            return ApiResponse.success("因子看板分析成功", result);

        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.fail("因子看板分析失败：" + e.getMessage());
        }
    }
}