package com.example.backend.controller;

import com.example.backend.common.ApiResponse;
import com.example.backend.service.DataService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.example.backend.dto.JqPriceDownloadRequest;
import com.example.backend.dto.JqIndexComponentsRequest;
import com.example.backend.dto.JqFactorDownloadRequest;

@RestController
@RequestMapping("/api/data")
public class DataController {

    private final DataService dataService;

    public DataController(DataService dataService) {
        this.dataService = dataService;
    }

    @GetMapping
    public ApiResponse<?> listData(@RequestParam("user_id") String userId) {
        return dataService.listData(userId);
    }

    @PostMapping("/upload")
    public ApiResponse<?> uploadData(@RequestParam("user_id") String userId,
                                     @RequestParam("data_name") String dataName,
                                     @RequestParam(value = "start_time", required = false) String startTime,
                                     @RequestParam(value = "end_time", required = false) String endTime,
                                     @RequestParam("file") MultipartFile file) {
        return dataService.uploadData(userId, dataName, startTime, endTime, file);
    }

    @DeleteMapping("/{dataId}")
    public ApiResponse<?> deleteData(@PathVariable Integer dataId) {
        return dataService.deleteData(dataId);
    }

    @GetMapping("/{dataId}/download")
    public ResponseEntity<Resource> downloadData(@PathVariable Integer dataId) {
        Resource resource = dataService.downloadData(dataId);

        if (resource == null) {
            return ResponseEntity.notFound().build();
        }

        String filename = resource.getFilename();
        String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + encodedFilename)
                .body(resource);
    }

    @PostMapping("/jq/price")
    public ApiResponse<?> downloadJqPrice(@RequestBody JqPriceDownloadRequest request) {
        return dataService.downloadJqPrice(request);
    }

    @PostMapping("/jq/index-components")
    public ApiResponse<?> downloadJqIndexComponents(@RequestBody JqIndexComponentsRequest request) {
        return dataService.downloadJqIndexComponents(request);
    }

    @PostMapping("/jq/factor")
    public ApiResponse<?> downloadJqFactor(@RequestBody JqFactorDownloadRequest request) {
        return dataService.downloadJqFactor(request);
    }
}