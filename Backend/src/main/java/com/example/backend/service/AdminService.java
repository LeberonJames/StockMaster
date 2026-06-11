package com.example.backend.service;

import com.example.backend.common.ApiResponse;
import org.springframework.core.io.Resource;

public interface AdminService {

    boolean isAdminUser(String userId);

    ApiResponse<?> getStatistics(String adminUserId);

    ApiResponse<?> listBacktests(String adminUserId, Integer page, Integer size);

    ApiResponse<?> listRecentBacktests(String adminUserId, Integer size);

    ApiResponse<?> getBacktest(String adminUserId, Integer backtestId);

    ApiResponse<?> listUsers(String adminUserId, Integer page, Integer size);

    ApiResponse<?> listData(String adminUserId, Integer page, Integer size);

    ApiResponse<?> previewData(String adminUserId, Integer dataId, Integer rows);

    Resource downloadData(String adminUserId, Integer dataId);

    ApiResponse<?> deleteData(String adminUserId, Integer dataId);

    ApiResponse<?> listPosts(String adminUserId, Integer page, Integer size);

    ApiResponse<?> getPost(String adminUserId, Integer postId);

    ApiResponse<?> deletePost(String adminUserId, Integer postId);

    ApiResponse<?> listComments(String adminUserId, Integer postId, Integer page, Integer size);

    ApiResponse<?> deleteComment(String adminUserId, Integer commentId);
}
