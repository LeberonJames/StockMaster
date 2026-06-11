package com.example.backend.service.impl;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.DataCreateResponse;
import com.example.backend.dto.DataListItemResponse;
import com.example.backend.dto.JqFactorDownloadRequest;
import com.example.backend.dto.JqIndexComponentsRequest;
import com.example.backend.dto.JqPriceDownloadRequest;
import com.example.backend.entity.DataInfo;
import com.example.backend.repository.DataInfoRepository;
import com.example.backend.service.DataService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DataServiceImpl implements DataService {

    private final DataInfoRepository dataInfoRepository;

    @Value("${app.file.data-dir:F:/bishe/Backend/files/data}")
    private String dataDir;

    @Value("${app.python.executable}")
    private String pythonExecutable;

    @Value("${app.python.work-dir}")
    private String pythonWorkDir;

    @Value("${app.python.stock-data-dir}")
    private String stockDataDir;

    @Value("${app.python.jq-script}")
    private String jqScript;

    public DataServiceImpl(DataInfoRepository dataInfoRepository) {
        this.dataInfoRepository = dataInfoRepository;
    }

    @Override
    public ApiResponse<?> listData(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return ApiResponse.fail("用户编号不能为空");
        }

        List<DataInfo> list = dataInfoRepository.findByUserIdOrDataTypeOrderByDataIdDesc(userId, 0);

        List<DataListItemResponse> result = list.stream()
                .map(item -> {
                    DataListItemResponse response = new DataListItemResponse(
                            item.getDataId(),
                            item.getDataName(),
                            item.getDataType(),
                            item.getStartTime(),
                            item.getEndTime()
                    );

                    response.setDataSource(item.getDataSource());
                    response.setTsCode(item.getTsCode());
                    response.setFileName(item.getFileName());
                    response.setCreateTime(
                            item.getCreateTime() == null ? "" : item.getCreateTime().toString()
                    );

                    return response;
                })
                .collect(Collectors.toList());

        Map<String, Object> data = new HashMap<>();
        data.put("datas", result);

        return ApiResponse.success("获取数据列表成功", data);
    }

    @Override
    public ApiResponse<?> uploadData(String userId,
                                     String dataName,
                                     String startTime,
                                     String endTime,
                                     MultipartFile file) {
        if (userId == null || userId.trim().isEmpty()) {
            return ApiResponse.fail("用户编号不能为空");
        }

        if (dataName == null || dataName.trim().isEmpty()) {
            return ApiResponse.fail("数据名称不能为空");
        }

        if (file == null || file.isEmpty()) {
            return ApiResponse.fail("上传文件不能为空");
        }

        try {
            File dir = new File(dataDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            String originalFilename = file.getOriginalFilename();
            String suffix = "";

            if (originalFilename != null && originalFilename.contains(".")) {
                suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
            }

            String savedFileName = UUID.randomUUID() + suffix;
            File dest = new File(dir, savedFileName);

            file.transferTo(dest);

            DataInfo dataInfo = new DataInfo();
            dataInfo.setUserId(userId);
            dataInfo.setDataName(dataName);
            dataInfo.setDataType(1);
            dataInfo.setStartTime(startTime);
            dataInfo.setEndTime(endTime);
            dataInfo.setDataPath(dest.getAbsolutePath());

            DataInfo saved = dataInfoRepository.save(dataInfo);

            return ApiResponse.success("上传成功", new DataCreateResponse(saved.getDataId()));
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.fail("上传失败：" + e.getMessage());
        }
    }

    @Override
    public ApiResponse<?> deleteData(Integer dataId) {
        if (dataId == null) {
            return ApiResponse.fail("数据编号不能为空");
        }

        DataInfo dataInfo = dataInfoRepository.findById(dataId).orElse(null);
        if (dataInfo == null) {
            return ApiResponse.fail("数据不存在");
        }

        if (dataInfo.getDataPath() != null) {
            File file = new File(dataInfo.getDataPath());
            if (file.exists()) {
                file.delete();
            }
        }

        dataInfoRepository.deleteById(dataId);

        return ApiResponse.success("删除成功");
    }

    @Override
    public Resource downloadData(Integer dataId) {
        DataInfo dataInfo = dataInfoRepository.findById(dataId).orElse(null);

        if (dataInfo == null || dataInfo.getDataPath() == null) {
            return null;
        }

        File file = new File(dataInfo.getDataPath());

        if (!file.exists()) {
            return null;
        }

        return new FileSystemResource(file);
    }

    private String runPythonScript(String... args) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(args);
        pb.directory(new File(pythonWorkDir));
        pb.redirectErrorStream(true);

        Process process = pb.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new RuntimeException(output);
        }

        return output;
    }

    private String jqToLocalCode(String code) {
        if (code == null) {
            return "";
        }
        return code.replace(".XSHE", ".SZ").replace(".XSHG", ".SH");
    }

    @Override
    public ApiResponse<?> downloadJqPrice(JqPriceDownloadRequest request) {
        try {
            if (request.getUserId() == null || request.getUserId().trim().isEmpty()) {
                return ApiResponse.fail("用户编号不能为空");
            }
            if (request.getTsCode() == null || request.getTsCode().trim().isEmpty()) {
                return ApiResponse.fail("股票代码不能为空");
            }
            if (request.getStartDate() == null || request.getEndDate() == null) {
                return ApiResponse.fail("开始日期和结束日期不能为空");
            }

            File dir = new File(stockDataDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            String localCode = jqToLocalCode(request.getTsCode().trim());
            String fileName = localCode + ".csv";
            File outputFile = new File(dir, fileName);

            runPythonScript(
                    pythonExecutable,
                    jqScript,
                    "price",
                    "--code", request.getTsCode().trim(),
                    "--start", request.getStartDate().trim(),
                    "--end", request.getEndDate().trim(),
                    "--output", outputFile.getAbsolutePath()
            );

            DataInfo dataInfo = new DataInfo();
            dataInfo.setUserId(request.getUserId());
            dataInfo.setDataName(
                    request.getDataName() == null || request.getDataName().trim().isEmpty()
                            ? localCode + "日频行情数据"
                            : request.getDataName()
            );
            dataInfo.setDataType(2);
            dataInfo.setDataPath(outputFile.getAbsolutePath());
            dataInfo.setStartTime(request.getStartDate());
            dataInfo.setEndTime(request.getEndDate());
            dataInfo.setDataSource("JQDATA");
            dataInfo.setTsCode(localCode);
            dataInfo.setFileName(fileName);
            dataInfo.setCreateTime(LocalDateTime.now());

            dataInfoRepository.save(dataInfo);

            return ApiResponse.success("行情数据下载成功", dataInfo);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.fail("行情数据下载失败：" + e.getMessage());
        }
    }

    @Override
    public ApiResponse<?> downloadJqIndexComponents(JqIndexComponentsRequest request) {
        try {
            if (request.getUserId() == null || request.getUserId().trim().isEmpty()) {
                return ApiResponse.fail("用户编号不能为空");
            }
            if (request.getIndexCode() == null || request.getIndexCode().trim().isEmpty()) {
                return ApiResponse.fail("指数代码不能为空");
            }
            if (request.getDate() == null || request.getDate().trim().isEmpty()) {
                return ApiResponse.fail("日期不能为空");
            }

            File dir = new File(stockDataDir).getParentFile();
            File componentDir = new File(dir, "components");
            if (!componentDir.exists()) {
                componentDir.mkdirs();
            }

            String safeIndexCode = request.getIndexCode().replace(".", "_");
            String fileName = safeIndexCode + "_components_" + request.getDate().replace("-", "") + ".csv";
            File outputFile = new File(componentDir, fileName);

            runPythonScript(
                    pythonExecutable,
                    jqScript,
                    "index_components",
                    "--index", request.getIndexCode().trim(),
                    "--date", request.getDate().trim(),
                    "--output", outputFile.getAbsolutePath()
            );

            DataInfo dataInfo = new DataInfo();
            dataInfo.setUserId(request.getUserId());
            dataInfo.setDataName(
                    request.getDataName() == null || request.getDataName().trim().isEmpty()
                            ? request.getIndexCode() + "指数成分股"
                            : request.getDataName()
            );
            dataInfo.setDataType(3);
            dataInfo.setDataPath(outputFile.getAbsolutePath());
            dataInfo.setStartTime(request.getDate());
            dataInfo.setEndTime(request.getDate());
            dataInfo.setDataSource("JQDATA");
            dataInfo.setTsCode(request.getIndexCode());
            dataInfo.setFileName(fileName);
            dataInfo.setCreateTime(LocalDateTime.now());

            dataInfoRepository.save(dataInfo);

            return ApiResponse.success("指数成分股下载成功", dataInfo);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.fail("指数成分股下载失败：" + e.getMessage());
        }
    }

    @Override
    public ApiResponse<?> downloadJqFactor(JqFactorDownloadRequest request) {
        try {
            if (request.getUserId() == null || request.getUserId().trim().isEmpty()) {
                return ApiResponse.fail("用户编号不能为空");
            }
            if (request.getFactors() == null || request.getFactors().trim().isEmpty()) {
                return ApiResponse.fail("因子名称不能为空");
            }
            if (request.getStartDate() == null || request.getEndDate() == null) {
                return ApiResponse.fail("开始日期和结束日期不能为空");
            }

            File dir = new File(stockDataDir).getParentFile();
            File factorDir = new File(dir, "factor");
            if (!factorDir.exists()) {
                factorDir.mkdirs();
            }

            String fileName = "factor_" + System.currentTimeMillis() + ".csv";
            File outputFile = new File(factorDir, fileName);

            String stocks = request.getStocks() == null ? "" : request.getStocks();

            runPythonScript(
                    pythonExecutable,
                    jqScript,
                    "factor",
                    "--stocks", stocks,
                    "--stock-pool", request.getStockPool() == null ? "" : request.getStockPool(),
                    "--factors", request.getFactors().trim(),
                    "--start", request.getStartDate().trim(),
                    "--end", request.getEndDate().trim(),
                    "--output", outputFile.getAbsolutePath()
            );

            DataInfo dataInfo = new DataInfo();
            dataInfo.setUserId(request.getUserId());
            dataInfo.setDataName(
                    request.getDataName() == null || request.getDataName().trim().isEmpty()
                            ? "聚宽因子数据"
                            : request.getDataName()
            );
            dataInfo.setDataType(4);
            dataInfo.setDataPath(outputFile.getAbsolutePath());
            dataInfo.setStartTime(request.getStartDate());
            dataInfo.setEndTime(request.getEndDate());
            dataInfo.setDataSource("JQDATA");
            dataInfo.setTsCode(request.getStockPool());
            dataInfo.setFileName(fileName);
            dataInfo.setCreateTime(LocalDateTime.now());

            dataInfoRepository.save(dataInfo);

            return ApiResponse.success("因子数据下载成功", dataInfo);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.fail("因子数据下载失败：" + e.getMessage());
        }
    }
}