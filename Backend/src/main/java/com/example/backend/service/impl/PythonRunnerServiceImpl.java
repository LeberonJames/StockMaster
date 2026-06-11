package com.example.backend.service.impl;

import com.example.backend.dto.BacktestResult;
import com.example.backend.mq.BacktestTaskMessage;
import com.example.backend.service.PythonRunnerService;
import org.apache.poi.util.Units;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

@Service
public class PythonRunnerServiceImpl implements PythonRunnerService {

    private static final int DEFAULT_TIMEOUT_SECONDS = 120;

    @Value("${app.python.executable}")
    private String pythonExecutable;

    @Value("${app.python.work-dir}")
    private String pythonWorkDir;

    @Value("${app.python.stock-data-dir}")
    private String stockDataDir;

    @Value("${app.file.strategy-dir}")
    private String strategyDir;

    @Value("${app.file.report-dir}")
    private String reportDir;

    @Value("${app.python.timeout-seconds:120}")
    private long timeoutSeconds;

    @Override
    public BacktestResult runBacktest(
            BacktestTaskMessage message,
            String strategyCode,
            Consumer<String> logConsumer,
            BiConsumer<Integer, String> progressConsumer
    ) throws Exception {
        if (strategyCode == null || strategyCode.trim().isEmpty()) {
            throw new RuntimeException("策略代码为空，无法运行回测");
        }

        File workDir = new File(pythonWorkDir);
        if (!workDir.exists()) {
            throw new RuntimeException("Python 回测引擎目录不存在: " + pythonWorkDir);
        }

        File stockDir = new File(stockDataDir);
        if (!stockDir.exists()) {
            throw new RuntimeException("历史行情目录不存在: " + stockDataDir);
        }

        File userStrategyDir = new File(strategyDir, message.getUserId());
        if (!userStrategyDir.exists() && !userStrategyDir.mkdirs()) {
            throw new RuntimeException("策略文件目录创建失败: " + userStrategyDir.getAbsolutePath());
        }

        String timeText = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        String strategyFileName = "strategy_" + message.getStrategyId() + "_" + timeText + ".py";
        File strategyFile = new File(userStrategyDir, strategyFileName);
        publishProgress(progressConsumer, 45, "正在写入策略文件");
        writeUtf8(strategyFile, strategyCode);

        // 先做 Python 语法检查。语法错误不进入正式回测，直接给前端错误提示。
        publishProgress(progressConsumer, 48, "正在检查策略语法");
        checkPythonSyntax(strategyFile, workDir, logConsumer);
        publishProgress(progressConsumer, 52, "策略语法检查通过");

        // 写 config.yml，确保 Python 引擎读到正确的 STOCK_DATA_PATH
        File configFile = new File(workDir, "config.yml");
        String configContent =
                "STOCK_DATA_PATH: \"" + stockDir.getAbsolutePath().replace("\\", "/") + "\"\n" +
                        "TS_TOKEN: \"\"\n";
        publishProgress(progressConsumer, 55, "正在写入回测配置");
        writeUtf8(configFile, configContent);

        ProcessBuilder builder = new ProcessBuilder(
                pythonExecutable,
                "-X",
                "utf8",
                strategyFile.getAbsolutePath()
        );

        builder.directory(workDir);
        builder.redirectErrorStream(true);
        preparePythonEnv(builder.environment(), workDir);

        long actualTimeoutSeconds = timeoutSeconds > 0 ? timeoutSeconds : DEFAULT_TIMEOUT_SECONDS;
        publishProgress(progressConsumer, 60, "Python 回测引擎运行中");
        String rawOutput = runProcessWithTimeout(
                builder,
                actualTimeoutSeconds,
                logConsumer,
                "Python 回测执行超时，已超过 " + actualTimeoutSeconds + " 秒，系统已自动停止该任务",
                progressConsumer,
                60,
                82,
                "Python 回测引擎运行中"
        );

        publishProgress(progressConsumer, 82, "正在解析回测结果");
        BacktestResult result = parseOutput(rawOutput);
        result.setRawOutput(rawOutput);

        // 复制 Python 生成的图表
        publishProgress(progressConsumer, 85, "正在整理回测产物");
        String bundleId = UUID.randomUUID().toString();

        File pythonChart = new File(workDir, "report/report.png");
        File pythonStat = new File(workDir, "report/stat.csv");
        File pythonOrder = new File(workDir, "report/order_hist.json");

        File reportRootDir = new File(reportDir);
        if (!reportRootDir.exists() && !reportRootDir.mkdirs()) {
            throw new RuntimeException("报告目录创建失败: " + reportRootDir.getAbsolutePath());
        }

        File chartCopy = null;

        if (pythonChart.exists()) {
            chartCopy = new File(reportRootDir, "backtest_" + bundleId + "_chart.png");
            Files.copy(pythonChart.toPath(), chartCopy.toPath(), StandardCopyOption.REPLACE_EXISTING);
            result.setChartImagePath(chartCopy.getAbsolutePath());
        }

        if (pythonStat.exists()) {
            File statCopy = new File(reportRootDir, "backtest_" + bundleId + "_stat.csv");
            Files.copy(pythonStat.toPath(), statCopy.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }

        if (pythonOrder.exists()) {
            File orderCopy = new File(reportRootDir, "backtest_" + bundleId + "_order.json");
            Files.copy(pythonOrder.toPath(), orderCopy.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }

        File docxFile = new File(reportRootDir, "backtest_" + bundleId + ".docx");
        publishProgress(progressConsumer, 88, "正在生成回测报告");
        generateDocxReport(docxFile, message, result);

        result.setReportPath(docxFile.getAbsolutePath());
        publishProgress(progressConsumer, 92, "回测报告生成完成");
        return result;
    }

    private void checkPythonSyntax(File strategyFile, File workDir, Consumer<String> logConsumer) throws Exception {
        ProcessBuilder syntaxBuilder = new ProcessBuilder(
                pythonExecutable,
                "-X",
                "utf8",
                "-m",
                "py_compile",
                strategyFile.getAbsolutePath()
        );
        syntaxBuilder.directory(workDir);
        syntaxBuilder.redirectErrorStream(true);
        preparePythonEnv(syntaxBuilder.environment(), workDir);

        try {
            runProcessWithTimeout(syntaxBuilder, 10, logConsumer, "策略代码语法检查超时，系统已停止执行");
        } catch (RuntimeException e) {
            String msg = e.getMessage() == null ? "" : e.getMessage();
            if (msg.contains("SyntaxError") || msg.contains("IndentationError") || msg.contains("TabError")) {
                throw new RuntimeException("策略代码存在语法问题，请检查代码后重新运行。\n" + simplifyPythonError(msg));
            }
            throw new RuntimeException("策略代码语法检查失败，请检查代码后重新运行。\n" + simplifyPythonError(msg));
        }
    }

    private String runProcessWithTimeout(ProcessBuilder builder,
                                         long timeout,
                                         Consumer<String> logConsumer,
                                         String timeoutMessage) throws Exception {
        return runProcessWithTimeout(builder, timeout, logConsumer, timeoutMessage, null, 0, 0, null);
    }

    private String runProcessWithTimeout(ProcessBuilder builder,
                                         long timeout,
                                         Consumer<String> logConsumer,
                                         String timeoutMessage,
                                         BiConsumer<Integer, String> progressConsumer,
                                         int progressStart,
                                         int progressEnd,
                                         String progressMessage) throws Exception {
        Process process = builder.start();
        StringBuilder outputBuilder = new StringBuilder();
        ScheduledExecutorService progressExecutor = startProgressTicker(
                progressConsumer,
                progressStart,
                progressEnd,
                progressMessage,
                timeout
        );

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<?> outputFuture = executor.submit(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    System.out.println("[Python] " + line);
                    synchronized (outputBuilder) {
                        outputBuilder.append(line).append(System.lineSeparator());
                    }
                    if (logConsumer != null) {
                        logConsumer.accept(line);
                    }
                }
            } catch (IOException e) {
                synchronized (outputBuilder) {
                    outputBuilder.append("读取 Python 输出失败: ").append(e.getMessage()).append(System.lineSeparator());
                }
            }
        });

        try {
            boolean finished = process.waitFor(timeout, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                process.waitFor(5, TimeUnit.SECONDS);
                outputFuture.cancel(true);
                executor.shutdownNow();
                throw new RuntimeException(timeoutMessage + currentOutput(outputBuilder));
            }

            outputFuture.get(5, TimeUnit.SECONDS);
            executor.shutdownNow();

            int exitCode = process.exitValue();
            String rawOutput;
            synchronized (outputBuilder) {
                rawOutput = outputBuilder.toString();
            }

            if (exitCode != 0) {
                throw new RuntimeException("Python 执行失败，exitCode=" + exitCode + "\n" + rawOutput);
            }

            return rawOutput;
        } finally {
            executor.shutdownNow();
            if (progressExecutor != null) {
                progressExecutor.shutdownNow();
            }
        }
    }

    private ScheduledExecutorService startProgressTicker(BiConsumer<Integer, String> progressConsumer,
                                                        int progressStart,
                                                        int progressEnd,
                                                        String progressMessage,
                                                        long timeout) {
        if (progressConsumer == null || progressEnd <= progressStart) {
            return null;
        }

        int maxProgress = progressEnd - 1;
        AtomicInteger lastProgress = new AtomicInteger(progressStart);
        long startedAt = System.nanoTime();
        long safeTimeout = Math.max(timeout, 1L);
        ScheduledExecutorService progressExecutor = Executors.newSingleThreadScheduledExecutor();

        progressExecutor.scheduleAtFixedRate(() -> {
            long elapsedSeconds = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - startedAt);
            int estimated = progressStart + (int) Math.min(
                    maxProgress - progressStart,
                    elapsedSeconds * (long) (maxProgress - progressStart) / safeTimeout
            );
            int previous = lastProgress.get();

            if (estimated > previous && lastProgress.compareAndSet(previous, estimated)) {
                publishProgress(progressConsumer, estimated, progressMessage);
            }
        }, 1, 1, TimeUnit.SECONDS);

        return progressExecutor;
    }

    private void publishProgress(BiConsumer<Integer, String> progressConsumer, int progress, String message) {
        if (progressConsumer != null) {
            progressConsumer.accept(progress, message);
        }
    }

    private void preparePythonEnv(Map<String, String> env, File workDir) {
        env.put("PYTHONUTF8", "1");
        env.put("PYTHONIOENCODING", "UTF-8");

        String oldPythonPath = env.getOrDefault("PYTHONPATH", "");
        if (oldPythonPath == null || oldPythonPath.isEmpty()) {
            env.put("PYTHONPATH", workDir.getAbsolutePath());
        } else {
            env.put("PYTHONPATH", workDir.getAbsolutePath() + File.pathSeparator + oldPythonPath);
        }
    }

    private String currentOutput(StringBuilder outputBuilder) {
        synchronized (outputBuilder) {
            if (outputBuilder.length() == 0) {
                return "";
            }
            return "\n当前已输出内容：\n" + outputBuilder;
        }
    }

    private String simplifyPythonError(String error) {
        if (error == null || error.isBlank()) {
            return "";
        }
        String[] lines = error.split("\\R");
        StringBuilder builder = new StringBuilder();
        for (String line : lines) {
            String text = line.trim();
            if (text.isEmpty()) {
                continue;
            }
            if (text.contains("File ") || text.contains("SyntaxError") || text.contains("IndentationError") || text.contains("TabError") || text.startsWith("^") || text.startsWith("~")) {
                builder.append(text).append(System.lineSeparator());
            }
        }
        return builder.length() == 0 ? error : builder.toString();
    }

    private BacktestResult parseOutput(String output) {
        BacktestResult result = new BacktestResult();
        result.setSy("0.000%");
        result.setNsy("0.000%");
        result.setHc("0.000%");
        result.setXp("0.000");

        String[] lines = output.split("\\R");
        for (String line : lines) {
            String text = line.trim().replace("：", ":");

            if (text.startsWith("策略收益")) {
                result.setSy(extractValue(text));
            } else if (text.startsWith("年化收益")) {
                result.setNsy(extractValue(text));
            } else if (text.startsWith("最大回撤率") || text.startsWith("最大回撤")) {
                result.setHc(extractValue(text));
            } else if (text.startsWith("夏普比率")) {
                result.setXp(extractValue(text));
            }
        }

        return result;
    }

    private String extractValue(String line) {
        int idx = line.indexOf(":");
        if (idx < 0) {
            return "";
        }
        return line.substring(idx + 1).trim();
    }

    private void generateDocxReport(File docxFile,
                                    BacktestTaskMessage message,
                                    BacktestResult result) throws Exception {

        try (XWPFDocument doc = new XWPFDocument();
             FileOutputStream fos = new FileOutputStream(docxFile)) {

            XWPFParagraph title = doc.createParagraph();
            title.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun titleRun = title.createRun();
            titleRun.setText("回测报告");
            titleRun.setBold(true);
            titleRun.setFontSize(20);

            XWPFParagraph p1 = doc.createParagraph();
            XWPFRun r1 = p1.createRun();
            r1.setText("回测时间：" + message.getTime());

            XWPFParagraph p2 = doc.createParagraph();
            XWPFRun r2 = p2.createRun();
            r2.setText("策略编号：" + message.getStrategyId());

            XWPFParagraph p3 = doc.createParagraph();
            XWPFRun r3 = p3.createRun();
            r3.setText("用户编号：" + message.getUserId());

            XWPFParagraph p4 = doc.createParagraph();
            XWPFRun r4 = p4.createRun();
            r4.setText("回测结果：");

            XWPFTable table = doc.createTable(2, 4);
            table.getRow(0).getCell(0).setText("策略收益");
            table.getRow(0).getCell(1).setText("年化收益");
            table.getRow(0).getCell(2).setText("最大回撤");
            table.getRow(0).getCell(3).setText("夏普比率");

            table.getRow(1).getCell(0).setText(result.getSy());
            table.getRow(1).getCell(1).setText(result.getNsy());
            table.getRow(1).getCell(2).setText(result.getHc());
            table.getRow(1).getCell(3).setText(result.getXp());

            if (result.getChartImagePath() != null && !result.getChartImagePath().isBlank()) {
                File imgFile = new File(result.getChartImagePath());
                if (imgFile.exists()) {
                    XWPFParagraph imgTitle = doc.createParagraph();
                    XWPFRun imgTitleRun = imgTitle.createRun();
                    imgTitleRun.addBreak();
                    imgTitleRun.setText("回测结果图表");

                    XWPFParagraph imgParagraph = doc.createParagraph();
                    imgParagraph.setAlignment(ParagraphAlignment.CENTER);

                    try (InputStream is = new FileInputStream(imgFile)) {
                        XWPFRun imgRun = imgParagraph.createRun();
                        imgRun.addPicture(
                                is,
                                XWPFDocument.PICTURE_TYPE_PNG,
                                imgFile.getName(),
                                Units.toEMU(480),
                                Units.toEMU(300)
                        );
                    }
                }
            }

            XWPFParagraph rawTitle = doc.createParagraph();
            XWPFRun rawTitleRun = rawTitle.createRun();
            rawTitleRun.addBreak();
            rawTitleRun.setText("控制台输出：");

            XWPFParagraph raw = doc.createParagraph();
            XWPFRun rawRun = raw.createRun();
            rawRun.setFontSize(10);
            rawRun.setText(result.getRawOutput() == null ? "" : result.getRawOutput());

            doc.write(fos);
        }
    }

    private void writeUtf8(File file, String content) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write(content);
        }
    }
}
