package com.example.backend.controller;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.forum.ForumAddCommentRequest;
import com.example.backend.dto.forum.ForumCreatePostRequest;
import com.example.backend.service.ForumService;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.bind.annotation.RestController;


import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/forum")
public class ForumController {

    private final ForumService forumService;

    @Value("${app.file.forum-dir}")
    private String forumDir;

    public ForumController(ForumService forumService) {
        this.forumService = forumService;
    }

    @PostMapping("/posts")
    public ApiResponse<?> createPost(@org.springframework.web.bind.annotation.RequestBody ForumCreatePostRequest request) {
        return forumService.createPost(request);
    }

    @GetMapping("/posts")
    public ApiResponse<?> listPosts(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "sortBy", required = false) String sortBy,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size
    ) {
        return forumService.listPosts(keyword, sortBy, page, size);
    }

    @GetMapping("/posts/{postId}")
    public ApiResponse<?> getPostDetail(
            @PathVariable("postId") Integer postId,
            @RequestParam(value = "user_id", required = false) String userId
    ) {
        return forumService.getPostDetail(postId, userId);
    }

    @PostMapping("/posts/{postId}/comments")
    public ApiResponse<?> addComment(
            @PathVariable("postId") Integer postId,
            @org.springframework.web.bind.annotation.RequestBody ForumAddCommentRequest request
    ) {
        return forumService.addComment(postId, request);
    }

    @PostMapping("/posts/{postId}/like")
    public ApiResponse<?> likePost(
            @PathVariable("postId") Integer postId,
            @RequestParam("user_id") String userId
    ) {
        return forumService.likePost(postId, userId);
    }

    @DeleteMapping("/posts/{postId}/like")
    public ApiResponse<?> unlikePost(
            @PathVariable("postId") Integer postId,
            @RequestParam("user_id") String userId
    ) {
        return forumService.unlikePost(postId, userId);
    }

    @PostMapping("/posts/{postId}/favorite")
    public ApiResponse<?> favoritePost(
            @PathVariable("postId") Integer postId,
            @RequestParam("user_id") String userId
    ) {
        return forumService.favoritePost(postId, userId);
    }

    @DeleteMapping("/posts/{postId}/favorite")
    public ApiResponse<?> unfavoritePost(
            @PathVariable("postId") Integer postId,
            @RequestParam("user_id") String userId
    ) {
        return forumService.unfavoritePost(postId, userId);
    }

    @GetMapping("/me/likes")
    public ApiResponse<?> listMyLikedPosts(
            @RequestParam("user_id") String userId,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "sortBy", required = false) String sortBy,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size
    ) {
        return forumService.listMyLikedPosts(userId, keyword, sortBy, page, size);
    }

    @GetMapping("/me/favorites")
    public ApiResponse<?> listMyFavoritePosts(
            @RequestParam("user_id") String userId,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "sortBy", required = false) String sortBy,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size
    ) {
        return forumService.listMyFavoritePosts(userId, keyword, sortBy, page, size);
    }

    @GetMapping("/posts/{postId}/report")
    public ResponseEntity<Resource> downloadPostReport(@PathVariable("postId") Integer postId) {
        Resource resource = forumService.downloadPostReport(postId);

        if (resource == null) {
            return ResponseEntity.notFound().build();
        }

        String filename = resource.getFilename();
        String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + encodedFilename)
                .body(resource);
    }
}