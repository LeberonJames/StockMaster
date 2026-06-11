package com.example.backend.service;

import com.example.backend.common.ApiResponse;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import com.example.backend.dto.JqPriceDownloadRequest;
import com.example.backend.dto.JqIndexComponentsRequest;
import com.example.backend.dto.JqFactorDownloadRequest;
import com.example.backend.common.ApiResponse;

public interface DataService {

    ApiResponse<?> listData(String userId);

    ApiResponse<?> uploadData(String userId,
                              String dataName,
                              String startTime,
                              String endTime,
                              MultipartFile file);

    ApiResponse<?> deleteData(Integer dataId);

    Resource downloadData(Integer dataId);

    ApiResponse<?> downloadJqPrice(JqPriceDownloadRequest request);

    ApiResponse<?> downloadJqIndexComponents(JqIndexComponentsRequest request);

    ApiResponse<?> downloadJqFactor(JqFactorDownloadRequest request);
}