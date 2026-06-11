package com.example.backend.controller;

import com.example.backend.common.ApiResponse;
import com.example.backend.service.AdminService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/statistics")
    public ApiResponse<?> getStatistics(@RequestParam("admin_user_id") String adminUserId) {
        return adminService.getStatistics(adminUserId);
    }

    @GetMapping("/backtests")
    public ApiResponse<?> listBacktests(@RequestParam("admin_user_id") String adminUserId,
                                        @RequestParam(value = "page", required = false) Integer page,
                                        @RequestParam(value = "size", required = false) Integer size) {
        return adminService.listBacktests(adminUserId, page, size);
    }

    @GetMapping("/backtests/recent")
    public ApiResponse<?> listRecentBacktests(@RequestParam("admin_user_id") String adminUserId,
                                             @RequestParam(value = "size", required = false) Integer size) {
        return adminService.listRecentBacktests(adminUserId, size);
    }

    @GetMapping("/backtests/{backtestId}")
    public ApiResponse<?> getBacktest(@RequestParam("admin_user_id") String adminUserId,
                                      @PathVariable Integer backtestId) {
        return adminService.getBacktest(adminUserId, backtestId);
    }

    @GetMapping("/users")
    public ApiResponse<?> listUsers(@RequestParam("admin_user_id") String adminUserId,
                                    @RequestParam(value = "page", required = false) Integer page,
                                    @RequestParam(value = "size", required = false) Integer size) {
        return adminService.listUsers(adminUserId, page, size);
    }

    @GetMapping("/data")
    public ApiResponse<?> listData(@RequestParam("admin_user_id") String adminUserId,
                                   @RequestParam(value = "page", required = false) Integer page,
                                   @RequestParam(value = "size", required = false) Integer size) {
        return adminService.listData(adminUserId, page, size);
    }

    @GetMapping("/data/{dataId}/preview")
    public ApiResponse<?> previewData(@RequestParam("admin_user_id") String adminUserId,
                                      @PathVariable Integer dataId,
                                      @RequestParam(value = "rows", required = false) Integer rows) {
        return adminService.previewData(adminUserId, dataId, rows);
    }

    @GetMapping("/data/{dataId}/download")
    public ResponseEntity<Resource> downloadData(@RequestParam("admin_user_id") String adminUserId,
                                                 @PathVariable Integer dataId) {
        if (!adminService.isAdminUser(adminUserId)) {
            return ResponseEntity.status(403).build();
        }

        Resource resource = adminService.downloadData(adminUserId, dataId);
        if (resource == null) {
            return ResponseEntity.notFound().build();
        }

        String filename = resource.getFilename();
        String encodedFilename = URLEncoder.encode(filename == null ? "data.csv" : filename, StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + encodedFilename)
                .body(resource);
    }

    @DeleteMapping("/data/{dataId}")
    public ApiResponse<?> deleteData(@RequestParam("admin_user_id") String adminUserId,
                                     @PathVariable Integer dataId) {
        return adminService.deleteData(adminUserId, dataId);
    }

    @GetMapping("/posts")
    public ApiResponse<?> listPosts(@RequestParam("admin_user_id") String adminUserId,
                                    @RequestParam(value = "page", required = false) Integer page,
                                    @RequestParam(value = "size", required = false) Integer size) {
        return adminService.listPosts(adminUserId, page, size);
    }

    @GetMapping("/posts/{postId}")
    public ApiResponse<?> getPost(@RequestParam("admin_user_id") String adminUserId,
                                  @PathVariable Integer postId) {
        return adminService.getPost(adminUserId, postId);
    }

    @DeleteMapping("/posts/{postId}")
    public ApiResponse<?> deletePost(@RequestParam("admin_user_id") String adminUserId,
                                     @PathVariable Integer postId) {
        return adminService.deletePost(adminUserId, postId);
    }

    @GetMapping("/comments")
    public ApiResponse<?> listComments(@RequestParam("admin_user_id") String adminUserId,
                                       @RequestParam(value = "post_id", required = false) Integer postId,
                                       @RequestParam(value = "page", required = false) Integer page,
                                       @RequestParam(value = "size", required = false) Integer size) {
        return adminService.listComments(adminUserId, postId, page, size);
    }

    @DeleteMapping("/comments/{commentId}")
    public ApiResponse<?> deleteComment(@RequestParam("admin_user_id") String adminUserId,
                                        @PathVariable Integer commentId) {
        return adminService.deleteComment(adminUserId, commentId);
    }
}
