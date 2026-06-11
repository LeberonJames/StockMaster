package com.example.backend.service.impl;

import com.example.backend.common.ApiResponse;
import com.example.backend.dto.forum.ForumAddCommentRequest;
import com.example.backend.dto.forum.ForumCreatePostRequest;
import com.example.backend.entity.ForumComment;
import com.example.backend.entity.ForumPost;
import com.example.backend.entity.ForumPostFavorite;
import com.example.backend.entity.ForumPostLike;
import com.example.backend.mongo.ForumPostCodeDocument;
import com.example.backend.repository.ForumCommentRepository;
import com.example.backend.repository.ForumPostCodeRepository;
import com.example.backend.repository.ForumPostFavoriteRepository;
import com.example.backend.repository.ForumPostLikeRepository;
import com.example.backend.repository.ForumPostRepository;
import com.example.backend.service.ForumService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.example.backend.entity.Backtest;
import com.example.backend.repository.BacktestRepository;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;

import java.io.File;

@Service
public class ForumServiceImpl implements ForumService {

    private final ForumPostRepository forumPostRepository;
    private final ForumCommentRepository forumCommentRepository;
    private final ForumPostLikeRepository forumPostLikeRepository;
    private final ForumPostFavoriteRepository forumPostFavoriteRepository;
    private final ForumPostCodeRepository forumPostCodeRepository;
    private final BacktestRepository backtestRepository;

    public ForumServiceImpl(ForumPostRepository forumPostRepository,
                            ForumCommentRepository forumCommentRepository,
                            ForumPostLikeRepository forumPostLikeRepository,
                            ForumPostFavoriteRepository forumPostFavoriteRepository,
                            ForumPostCodeRepository forumPostCodeRepository,
                            BacktestRepository backtestRepository) {
        this.forumPostRepository = forumPostRepository;
        this.forumCommentRepository = forumCommentRepository;
        this.forumPostLikeRepository = forumPostLikeRepository;
        this.forumPostFavoriteRepository = forumPostFavoriteRepository;
        this.forumPostCodeRepository = forumPostCodeRepository;
        this.backtestRepository = backtestRepository;
    }

    @Override
    public ApiResponse<?> createPost(ForumCreatePostRequest request) {
        if (request == null) {
            return ApiResponse.fail("请求不能为空");
        }
        if (isBlank(request.getUserId())) {
            return ApiResponse.fail("用户不能为空");
        }
        if (isBlank(request.getTitle())) {
            return ApiResponse.fail("标题不能为空");
        }
        if (isBlank(request.getContent())) {
            return ApiResponse.fail("正文不能为空");
        }
        if (isBlank(request.getCode())) {
            return ApiResponse.fail("策略代码不能为空");
        }
        if (request.getBacktestId() == null) {
            return ApiResponse.fail("回测记录不能为空");
        }

        Backtest backtest = backtestRepository.findById(request.getBacktestId()).orElse(null);
        if (backtest == null) {
            return ApiResponse.fail("回测记录不存在");
        }
        if (isBlank(backtest.getReportPath())) {
            return ApiResponse.fail("该回测记录没有可下载报告");
        }

        ForumPost post = new ForumPost();
        post.setUserId(request.getUserId());
        post.setStrategyId(request.getStrategyId());
        post.setBacktestId(request.getBacktestId());
        post.setTitle(request.getTitle().trim());
        post.setContent(request.getContent().trim());
        post.setReportPath(backtest.getReportPath());

        ForumPost savedPost = forumPostRepository.save(post);

        ForumPostCodeDocument codeDocument = new ForumPostCodeDocument();
        codeDocument.setPostId(savedPost.getPostId());
        codeDocument.setUserId(request.getUserId());
        codeDocument.setStrategyId(request.getStrategyId());
        codeDocument.setCode(request.getCode());
        codeDocument.setCreatedTime(LocalDateTime.now().toString());
        codeDocument.setUpdatedTime(LocalDateTime.now().toString());
        forumPostCodeRepository.save(codeDocument);

        Map<String, Object> data = new HashMap<String, Object>();
        data.put("postId", savedPost.getPostId());
        data.put("reportPath", savedPost.getReportPath());

        return ApiResponse.success("发帖成功", data);
    }

    @Override
    public ApiResponse<?> listPosts(String keyword, String sortBy, Integer page, Integer size) {
        int pageNo = normalizePage(page);
        int pageSize = normalizeSize(size);

        Pageable pageable = PageRequest.of(pageNo, pageSize, buildSort(sortBy));

        Page<ForumPost> postPage;
        if (isBlank(keyword)) {
            postPage = forumPostRepository.findByStatus(1, pageable);
        } else {
            postPage = forumPostRepository.searchByKeyword(1, keyword.trim(), pageable);
        }

        return ApiResponse.success("获取帖子列表成功", buildPageData(postPage));
    }

    @Override
    public ApiResponse<?> getPostDetail(Integer postId, String userId) {
        if (postId == null) {
            return ApiResponse.fail("帖子编号不能为空");
        }

        ForumPost post = forumPostRepository.findById(postId).orElse(null);
        if (post == null || post.getStatus() == null || post.getStatus() != 1) {
            return ApiResponse.fail("帖子不存在");
        }

        ForumPostCodeDocument codeDocument = forumPostCodeRepository.findByPostId(postId).orElse(null);
        List<ForumComment> comments = forumCommentRepository.findByPostIdAndStatusOrderByCreatedTimeAsc(postId, 1);

        boolean liked = false;
        boolean favorited = false;
        if (!isBlank(userId)) {
            liked = forumPostLikeRepository.existsByPostIdAndUserId(postId, userId);
            favorited = forumPostFavoriteRepository.existsByPostIdAndUserId(postId, userId);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("post", buildPostMap(post));
        data.put("code", codeDocument == null ? "" : codeDocument.getCode());
        data.put("comments", buildCommentList(comments));
        data.put("liked", liked);
        data.put("favorited", favorited);

        return ApiResponse.success("获取帖子详情成功", data);
    }

    @Override
    public ApiResponse<?> addComment(Integer postId, ForumAddCommentRequest request) {
        if (postId == null) {
            return ApiResponse.fail("帖子编号不能为空");
        }
        if (request == null) {
            return ApiResponse.fail("请求不能为空");
        }
        if (isBlank(request.getUserId())) {
            return ApiResponse.fail("用户不能为空");
        }
        if (isBlank(request.getContent())) {
            return ApiResponse.fail("评论内容不能为空");
        }

        ForumPost post = forumPostRepository.findById(postId).orElse(null);
        if (post == null || post.getStatus() == null || post.getStatus() != 1) {
            return ApiResponse.fail("帖子不存在");
        }

        ForumComment comment = new ForumComment();
        comment.setPostId(postId);
        comment.setUserId(request.getUserId());
        comment.setParentCommentId(request.getParentCommentId());
        comment.setContent(request.getContent().trim());
        comment.setStatus(1);
        forumCommentRepository.save(comment);

        long commentCount = forumCommentRepository.countByPostIdAndStatus(postId, 1);
        post.setCommentCount((int) commentCount);
        forumPostRepository.save(post);

        return ApiResponse.success("评论成功");
    }

    @Override
    public ApiResponse<?> likePost(Integer postId, String userId) {
        if (postId == null) {
            return ApiResponse.fail("帖子编号不能为空");
        }
        if (isBlank(userId)) {
            return ApiResponse.fail("用户不能为空");
        }

        ForumPost post = forumPostRepository.findById(postId).orElse(null);
        if (post == null || post.getStatus() == null || post.getStatus() != 1) {
            return ApiResponse.fail("帖子不存在");
        }

        if (forumPostLikeRepository.existsByPostIdAndUserId(postId, userId)) {
            return ApiResponse.fail("已经点赞过了");
        }

        ForumPostLike like = new ForumPostLike();
        like.setPostId(postId);
        like.setUserId(userId);
        forumPostLikeRepository.save(like);

        long likeCount = forumPostLikeRepository.countByPostId(postId);
        post.setLikeCount((int) likeCount);
        forumPostRepository.save(post);

        return ApiResponse.success("点赞成功");
    }

    @Override
    public ApiResponse<?> unlikePost(Integer postId, String userId) {
        if (postId == null) {
            return ApiResponse.fail("帖子编号不能为空");
        }
        if (isBlank(userId)) {
            return ApiResponse.fail("用户不能为空");
        }

        forumPostLikeRepository.deleteByPostIdAndUserId(postId, userId);

        ForumPost post = forumPostRepository.findById(postId).orElse(null);
        if (post != null) {
            long likeCount = forumPostLikeRepository.countByPostId(postId);
            post.setLikeCount((int) likeCount);
            forumPostRepository.save(post);
        }

        return ApiResponse.success("取消点赞成功");
    }

    @Override
    public ApiResponse<?> favoritePost(Integer postId, String userId) {
        if (postId == null) {
            return ApiResponse.fail("帖子编号不能为空");
        }
        if (isBlank(userId)) {
            return ApiResponse.fail("用户不能为空");
        }

        ForumPost post = forumPostRepository.findById(postId).orElse(null);
        if (post == null || post.getStatus() == null || post.getStatus() != 1) {
            return ApiResponse.fail("帖子不存在");
        }

        if (forumPostFavoriteRepository.existsByPostIdAndUserId(postId, userId)) {
            return ApiResponse.fail("已经收藏过了");
        }

        ForumPostFavorite favorite = new ForumPostFavorite();
        favorite.setPostId(postId);
        favorite.setUserId(userId);
        forumPostFavoriteRepository.save(favorite);

        long favoriteCount = forumPostFavoriteRepository.countByPostId(postId);
        post.setFavoriteCount((int) favoriteCount);
        forumPostRepository.save(post);

        return ApiResponse.success("收藏成功");
    }

    @Override
    public ApiResponse<?> unfavoritePost(Integer postId, String userId) {
        if (postId == null) {
            return ApiResponse.fail("帖子编号不能为空");
        }
        if (isBlank(userId)) {
            return ApiResponse.fail("用户不能为空");
        }

        forumPostFavoriteRepository.deleteByPostIdAndUserId(postId, userId);

        ForumPost post = forumPostRepository.findById(postId).orElse(null);
        if (post != null) {
            long favoriteCount = forumPostFavoriteRepository.countByPostId(postId);
            post.setFavoriteCount((int) favoriteCount);
            forumPostRepository.save(post);
        }

        return ApiResponse.success("取消收藏成功");
    }

    @Override
    public ApiResponse<?> listMyLikedPosts(String userId, String keyword, String sortBy, Integer page, Integer size) {
        if (isBlank(userId)) {
            return ApiResponse.fail("用户不能为空");
        }

        List<Integer> postIds = forumPostLikeRepository.findPostIdsByUserId(userId);
        return listUserRelatedPosts(postIds, keyword, sortBy, page, size, "获取我的点赞列表成功");
    }

    @Override
    public ApiResponse<?> listMyFavoritePosts(String userId, String keyword, String sortBy, Integer page, Integer size) {
        if (isBlank(userId)) {
            return ApiResponse.fail("用户不能为空");
        }

        List<Integer> postIds = forumPostFavoriteRepository.findPostIdsByUserId(userId);
        return listUserRelatedPosts(postIds, keyword, sortBy, page, size, "获取我的收藏列表成功");
    }

    private ApiResponse<?> listUserRelatedPosts(List<Integer> postIds,
                                                String keyword,
                                                String sortBy,
                                                Integer page,
                                                Integer size,
                                                String successMessage) {
        int pageNo = normalizePage(page);
        int pageSize = normalizeSize(size);

        if (postIds == null || postIds.isEmpty()) {
            Map<String, Object> emptyData = new HashMap<>();
            emptyData.put("records", new ArrayList<>());
            emptyData.put("total", 0);
            emptyData.put("page", pageNo);
            emptyData.put("size", pageSize);
            return ApiResponse.success(successMessage, emptyData);
        }

        Pageable pageable = PageRequest.of(pageNo, pageSize, buildSort(sortBy));
        Page<ForumPost> postPage = forumPostRepository.findByPostIdInAndStatus(postIds, 1, pageable);

        List<Map<String, Object>> records = new ArrayList<>();
        for (ForumPost post : postPage.getContent()) {
            if (isBlank(keyword)) {
                records.add(buildPostMap(post));
            } else {
                String k = keyword.trim();
                boolean matchTitle = post.getTitle() != null && post.getTitle().contains(k);
                boolean matchContent = post.getContent() != null && post.getContent().contains(k);
                if (matchTitle || matchContent) {
                    records.add(buildPostMap(post));
                }
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", postPage.getTotalElements());
        data.put("page", pageNo);
        data.put("size", pageSize);

        return ApiResponse.success(successMessage, data);
    }

    private Map<String, Object> buildPageData(Page<ForumPost> postPage) {
        List<Map<String, Object>> records = new ArrayList<>();
        for (ForumPost post : postPage.getContent()) {
            records.add(buildPostMap(post));
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", postPage.getTotalElements());
        data.put("page", postPage.getNumber());
        data.put("size", postPage.getSize());
        return data;
    }

    private Map<String, Object> buildPostMap(ForumPost post) {
        Map<String, Object> item = new HashMap<String, Object>();
        item.put("postId", post.getPostId());
        item.put("userId", post.getUserId());
        item.put("strategyId", post.getStrategyId());
        item.put("backtestId", post.getBacktestId());
        item.put("title", post.getTitle());
        item.put("content", post.getContent());
        item.put("reportPath", post.getReportPath());
        item.put("likeCount", post.getLikeCount());
        item.put("favoriteCount", post.getFavoriteCount());
        item.put("commentCount", post.getCommentCount());
        item.put("createdTime", post.getCreatedTime());
        item.put("updatedTime", post.getUpdatedTime());
        return item;
    }

    private List<Map<String, Object>> buildCommentList(List<ForumComment> comments) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (ForumComment comment : comments) {
            Map<String, Object> item = new HashMap<>();
            item.put("commentId", comment.getCommentId());
            item.put("postId", comment.getPostId());
            item.put("userId", comment.getUserId());
            item.put("parentCommentId", comment.getParentCommentId());
            item.put("content", comment.getContent());
            item.put("createdTime", comment.getCreatedTime());
            list.add(item);
        }
        return list;
    }

    private Sort buildSort(String sortBy) {
        if (sortBy == null) {
            return Sort.by(Sort.Direction.DESC, "createdTime");
        }

        String value = sortBy.trim().toLowerCase();
        switch (value) {
            case "like":
            case "likecount":
                return Sort.by(Sort.Direction.DESC, "likeCount")
                        .and(Sort.by(Sort.Direction.DESC, "createdTime"));
            case "favorite":
            case "favoritecount":
                return Sort.by(Sort.Direction.DESC, "favoriteCount")
                        .and(Sort.by(Sort.Direction.DESC, "createdTime"));
            case "comment":
            case "commentcount":
                return Sort.by(Sort.Direction.DESC, "commentCount")
                        .and(Sort.by(Sort.Direction.DESC, "createdTime"));
            case "oldest":
                return Sort.by(Sort.Direction.ASC, "createdTime");
            case "latest":
            case "time":
            default:
                return Sort.by(Sort.Direction.DESC, "createdTime");
        }
    }

    private int normalizePage(Integer page) {
        if (page == null || page < 0) {
            return 0;
        }
        return page;
    }

    private int normalizeSize(Integer size) {
        if (size == null || size <= 0) {
            return 10;
        }
        if (size > 50) {
            return 50;
        }
        return size;
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    @Override
    public Resource downloadPostReport(Integer postId) {
        if (postId == null) {
            return null;
        }

        ForumPost post = forumPostRepository.findById(postId).orElse(null);
        if (post == null || isBlank(post.getReportPath())) {
            return null;
        }

        try {
            File file = new File(post.getReportPath());
            if (!file.exists()) {
                return null;
            }
            return new UrlResource(file.toURI());
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}