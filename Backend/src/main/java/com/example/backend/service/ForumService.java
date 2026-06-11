package com.example.backend.service;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.forum.ForumAddCommentRequest;
import com.example.backend.dto.forum.ForumCreatePostRequest;
import org.springframework.core.io.Resource;

public interface ForumService {

    ApiResponse<?> createPost(ForumCreatePostRequest request);

    ApiResponse<?> listPosts(String keyword, String sortBy, Integer page, Integer size);

    ApiResponse<?> getPostDetail(Integer postId, String userId);

    ApiResponse<?> addComment(Integer postId, ForumAddCommentRequest request);

    ApiResponse<?> likePost(Integer postId, String userId);

    ApiResponse<?> unlikePost(Integer postId, String userId);

    ApiResponse<?> favoritePost(Integer postId, String userId);

    ApiResponse<?> unfavoritePost(Integer postId, String userId);

    ApiResponse<?> listMyLikedPosts(String userId, String keyword, String sortBy, Integer page, Integer size);

    ApiResponse<?> listMyFavoritePosts(String userId, String keyword, String sortBy, Integer page, Integer size);

    Resource downloadPostReport(Integer postId);
}