package com.example.backend.service.impl;

import com.example.backend.common.ApiResponse;
import com.example.backend.entity.Backtest;
import com.example.backend.entity.DataInfo;
import com.example.backend.entity.ForumComment;
import com.example.backend.entity.ForumPost;
import com.example.backend.entity.User;
import com.example.backend.mongo.ForumPostCodeDocument;
import com.example.backend.repository.BacktestRepository;
import com.example.backend.repository.DataInfoRepository;
import com.example.backend.repository.ForumCommentRepository;
import com.example.backend.repository.ForumPostCodeRepository;
import com.example.backend.repository.ForumPostRepository;
import com.example.backend.repository.UserRepository;
import com.example.backend.service.AdminService;
import com.example.backend.service.DataService;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminServiceImpl implements AdminService {

    private static final String ROLE_ADMIN = "ADMIN";
    private static final String FILE_OK = "OK";
    private static final String FILE_PATH_MISSING = "PATH_MISSING";
    private static final String FILE_MISSING = "FILE_MISSING";

    private final UserRepository userRepository;
    private final BacktestRepository backtestRepository;
    private final DataInfoRepository dataInfoRepository;
    private final DataService dataService;
    private final ForumPostRepository forumPostRepository;
    private final ForumCommentRepository forumCommentRepository;
    private final ForumPostCodeRepository forumPostCodeRepository;

    public AdminServiceImpl(UserRepository userRepository,
                            BacktestRepository backtestRepository,
                            DataInfoRepository dataInfoRepository,
                            DataService dataService,
                            ForumPostRepository forumPostRepository,
                            ForumCommentRepository forumCommentRepository,
                            ForumPostCodeRepository forumPostCodeRepository) {
        this.userRepository = userRepository;
        this.backtestRepository = backtestRepository;
        this.dataInfoRepository = dataInfoRepository;
        this.dataService = dataService;
        this.forumPostRepository = forumPostRepository;
        this.forumCommentRepository = forumCommentRepository;
        this.forumPostCodeRepository = forumPostCodeRepository;
    }

    @Override
    public boolean isAdminUser(String userId) {
        if (isBlank(userId)) {
            return false;
        }

        User user = userRepository.findById(userId).orElse(null);
        return user != null && ROLE_ADMIN.equalsIgnoreCase(user.getRole());
    }

    @Override
    public ApiResponse<?> getStatistics(String adminUserId) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }

        Map<String, Object> dataQuality = countDataFileStatus();

        Map<String, Object> data = new HashMap<>();
        data.put("userCount", userRepository.count());
        data.put("adminCount", userRepository.countByRole(ROLE_ADMIN));
        data.put("backtestCount", backtestRepository.count());
        data.put("dataCount", dataInfoRepository.count());
        data.put("postCount", forumPostRepository.count());
        data.put("commentCount", forumCommentRepository.count());
        data.put("dataPathMissingCount", dataQuality.get("pathMissingCount"));
        data.put("dataFileMissingCount", dataQuality.get("fileMissingCount"));
        data.put("dataAbnormalCount", dataQuality.get("abnormalCount"));

        return ApiResponse.success("获取管理员统计成功", data);
    }

    @Override
    public ApiResponse<?> listBacktests(String adminUserId, Integer page, Integer size) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }

        Pageable pageable = PageRequest.of(
                normalizePage(page),
                normalizeSize(size),
                Sort.by(Sort.Direction.DESC, "backtestId")
        );
        Page<Backtest> backtestPage = backtestRepository.findAllByOrderByBacktestIdDesc(pageable);

        List<Map<String, Object>> records = new ArrayList<>();
        for (Backtest backtest : backtestPage.getContent()) {
            records.add(buildBacktestMap(backtest));
        }

        return ApiResponse.success("获取回测列表成功", buildPageData(backtestPage, records));
    }

    @Override
    public ApiResponse<?> listRecentBacktests(String adminUserId, Integer size) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }

        int pageSize = normalizeSize(size);
        Pageable pageable = PageRequest.of(0, pageSize, Sort.by(Sort.Direction.DESC, "backtestId"));
        Page<Backtest> backtestPage = backtestRepository.findAllByOrderByBacktestIdDesc(pageable);

        List<Map<String, Object>> records = new ArrayList<>();
        for (Backtest backtest : backtestPage.getContent()) {
            records.add(buildBacktestMap(backtest));
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        return ApiResponse.success("获取最近回测成功", data);
    }

    @Override
    public ApiResponse<?> getBacktest(String adminUserId, Integer backtestId) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }
        if (backtestId == null) {
            return ApiResponse.fail("回测编号不能为空");
        }

        Backtest backtest = backtestRepository.findById(backtestId).orElse(null);
        if (backtest == null) {
            return ApiResponse.fail("回测记录不存在");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("backtest", buildBacktestMap(backtest));
        return ApiResponse.success("获取回测详情成功", data);
    }

    @Override
    public ApiResponse<?> listUsers(String adminUserId, Integer page, Integer size) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }

        Pageable pageable = PageRequest.of(
                normalizePage(page),
                normalizeSize(size),
                Sort.by(Sort.Direction.ASC, "userId")
        );
        Page<User> userPage = userRepository.findAll(pageable);

        List<Map<String, Object>> records = new ArrayList<>();
        for (User user : userPage.getContent()) {
            Map<String, Object> item = new HashMap<>();
            item.put("userId", user.getUserId());
            item.put("role", user.getRole());
            records.add(item);
        }

        return ApiResponse.success("获取用户列表成功", buildPageData(userPage, records));
    }

    @Override
    public ApiResponse<?> listData(String adminUserId, Integer page, Integer size) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }

        Pageable pageable = PageRequest.of(
                normalizePage(page),
                normalizeSize(size),
                Sort.by(Sort.Direction.DESC, "dataId")
        );
        Page<DataInfo> dataPage = dataInfoRepository.findAllByOrderByDataIdDesc(pageable);

        List<Map<String, Object>> records = new ArrayList<>();
        for (DataInfo dataInfo : dataPage.getContent()) {
            records.add(buildDataMap(dataInfo));
        }

        return ApiResponse.success("获取数据列表成功", buildPageData(dataPage, records));
    }

    @Override
    public ApiResponse<?> previewData(String adminUserId, Integer dataId, Integer rows) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }
        if (dataId == null) {
            return ApiResponse.fail("数据编号不能为空");
        }

        DataInfo dataInfo = dataInfoRepository.findById(dataId).orElse(null);
        if (dataInfo == null) {
            return ApiResponse.fail("数据不存在");
        }

        String fileStatus = getFileStatus(dataInfo.getDataPath());
        if (!FILE_OK.equals(fileStatus)) {
            return ApiResponse.fail("数据文件不可预览：" + describeFileStatus(fileStatus));
        }

        int rowLimit = normalizePreviewRows(rows);
        List<String> headers = new ArrayList<>();
        List<List<String>> previewRows = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(new File(dataInfo.getDataPath()).toPath(), StandardCharsets.UTF_8)) {
            String headerLine = reader.readLine();
            if (headerLine != null) {
                headers = parseCsvLine(removeUtf8Bom(headerLine));
            }

            String line;
            while ((line = reader.readLine()) != null && previewRows.size() < rowLimit) {
                previewRows.add(parseCsvLine(line));
            }
        } catch (Exception e) {
            return ApiResponse.fail("预览失败：" + e.getMessage());
        }

        Map<String, Object> data = new HashMap<>();
        data.put("data", buildDataMap(dataInfo));
        data.put("headers", headers);
        data.put("rows", previewRows);
        data.put("limit", rowLimit);
        data.put("rowCount", previewRows.size());

        return ApiResponse.success("预览数据成功", data);
    }

    @Override
    public Resource downloadData(String adminUserId, Integer dataId) {
        if (!isAdminUser(adminUserId)) {
            return null;
        }
        return dataService.downloadData(dataId);
    }

    @Override
    public ApiResponse<?> deleteData(String adminUserId, Integer dataId) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }
        return dataService.deleteData(dataId);
    }

    @Override
    public ApiResponse<?> listPosts(String adminUserId, Integer page, Integer size) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }

        Pageable pageable = PageRequest.of(
                normalizePage(page),
                normalizeSize(size),
                Sort.by(Sort.Direction.DESC, "createdTime")
        );
        Page<ForumPost> postPage = forumPostRepository.findAll(pageable);

        List<Map<String, Object>> records = new ArrayList<>();
        for (ForumPost post : postPage.getContent()) {
            records.add(buildPostMap(post));
        }

        return ApiResponse.success("获取帖子列表成功", buildPageData(postPage, records));
    }

    @Override
    public ApiResponse<?> getPost(String adminUserId, Integer postId) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }
        if (postId == null) {
            return ApiResponse.fail("帖子编号不能为空");
        }

        ForumPost post = forumPostRepository.findById(postId).orElse(null);
        if (post == null) {
            return ApiResponse.fail("帖子不存在");
        }

        ForumPostCodeDocument codeDocument = forumPostCodeRepository.findByPostId(postId).orElse(null);

        Map<String, Object> data = new HashMap<>();
        data.put("post", buildPostMap(post));
        data.put("code", codeDocument == null ? "" : codeDocument.getCode());

        return ApiResponse.success("获取帖子详情成功", data);
    }

    @Override
    public ApiResponse<?> deletePost(String adminUserId, Integer postId) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }
        if (postId == null) {
            return ApiResponse.fail("帖子编号不能为空");
        }

        ForumPost post = forumPostRepository.findById(postId).orElse(null);
        if (post == null) {
            return ApiResponse.fail("帖子不存在");
        }

        post.setStatus(0);
        forumPostRepository.save(post);
        return ApiResponse.success("帖子已删除");
    }

    @Override
    public ApiResponse<?> listComments(String adminUserId, Integer postId, Integer page, Integer size) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }

        Pageable pageable = PageRequest.of(
                normalizePage(page),
                normalizeSize(size),
                Sort.by(Sort.Direction.DESC, "createdTime")
        );
        Page<ForumComment> commentPage = postId == null
                ? forumCommentRepository.findAll(pageable)
                : forumCommentRepository.findByPostId(postId, pageable);

        List<Map<String, Object>> records = new ArrayList<>();
        for (ForumComment comment : commentPage.getContent()) {
            records.add(buildCommentMap(comment));
        }

        return ApiResponse.success("获取评论列表成功", buildPageData(commentPage, records));
    }

    @Override
    public ApiResponse<?> deleteComment(String adminUserId, Integer commentId) {
        if (!isAdminUser(adminUserId)) {
            return forbidden();
        }
        if (commentId == null) {
            return ApiResponse.fail("评论编号不能为空");
        }

        ForumComment comment = forumCommentRepository.findById(commentId).orElse(null);
        if (comment == null) {
            return ApiResponse.fail("评论不存在");
        }

        comment.setStatus(0);
        forumCommentRepository.save(comment);

        ForumPost post = forumPostRepository.findById(comment.getPostId()).orElse(null);
        if (post != null) {
            post.setCommentCount((int) forumCommentRepository.countByPostIdAndStatus(post.getPostId(), 1));
            forumPostRepository.save(post);
        }

        return ApiResponse.success("评论已删除");
    }

    private Map<String, Object> buildBacktestMap(Backtest backtest) {
        String reportStatus = getFileStatus(backtest.getReportPath());

        Map<String, Object> item = new HashMap<>();
        item.put("backtestId", backtest.getBacktestId());
        item.put("strategyId", backtest.getStrategyId());
        item.put("dataId", backtest.getDataId());
        item.put("time", backtest.getTime());
        item.put("sy", backtest.getSy());
        item.put("nsy", backtest.getNsy());
        item.put("hc", backtest.getHc());
        item.put("xp", backtest.getXp());
        item.put("reportPath", backtest.getReportPath());
        item.put("reportStatus", reportStatus);
        item.put("reportStatusText", describeFileStatus(reportStatus));
        item.put("reportExists", FILE_OK.equals(reportStatus));
        return item;
    }

    private Map<String, Object> buildDataMap(DataInfo dataInfo) {
        String fileStatus = getFileStatus(dataInfo.getDataPath());

        Map<String, Object> item = new HashMap<>();
        item.put("dataId", dataInfo.getDataId());
        item.put("dataName", dataInfo.getDataName());
        item.put("dataType", dataInfo.getDataType());
        item.put("dataTypeText", formatDataType(dataInfo.getDataType()));
        item.put("dataPath", dataInfo.getDataPath());
        item.put("userId", dataInfo.getUserId());
        item.put("startTime", dataInfo.getStartTime());
        item.put("endTime", dataInfo.getEndTime());
        item.put("dataSource", dataInfo.getDataSource());
        item.put("tsCode", dataInfo.getTsCode());
        item.put("fileName", dataInfo.getFileName());
        item.put("createTime", dataInfo.getCreateTime());
        item.put("fileStatus", fileStatus);
        item.put("fileStatusText", describeFileStatus(fileStatus));
        item.put("fileExists", FILE_OK.equals(fileStatus));
        item.put("abnormal", !FILE_OK.equals(fileStatus));
        item.put("abnormalReason", FILE_OK.equals(fileStatus) ? "" : describeFileStatus(fileStatus));
        return item;
    }

    private Map<String, Object> buildPostMap(ForumPost post) {
        Map<String, Object> item = new HashMap<>();
        item.put("postId", post.getPostId());
        item.put("userId", post.getUserId());
        item.put("strategyId", post.getStrategyId());
        item.put("backtestId", post.getBacktestId());
        item.put("title", post.getTitle());
        item.put("content", post.getContent());
        item.put("contentPreview", previewText(post.getContent(), 120));
        item.put("reportPath", post.getReportPath());
        item.put("likeCount", post.getLikeCount());
        item.put("favoriteCount", post.getFavoriteCount());
        item.put("commentCount", post.getCommentCount());
        item.put("status", post.getStatus());
        item.put("statusText", Integer.valueOf(1).equals(post.getStatus()) ? "正常" : "已删除");
        item.put("createdTime", post.getCreatedTime());
        item.put("updatedTime", post.getUpdatedTime());
        return item;
    }

    private Map<String, Object> buildCommentMap(ForumComment comment) {
        Map<String, Object> item = new HashMap<>();
        item.put("commentId", comment.getCommentId());
        item.put("postId", comment.getPostId());
        item.put("userId", comment.getUserId());
        item.put("parentCommentId", comment.getParentCommentId());
        item.put("content", comment.getContent());
        item.put("contentPreview", previewText(comment.getContent(), 120));
        item.put("status", comment.getStatus());
        item.put("statusText", Integer.valueOf(1).equals(comment.getStatus()) ? "正常" : "已删除");
        item.put("createdTime", comment.getCreatedTime());
        return item;
    }

    private Map<String, Object> buildPageData(Page<?> page, List<Map<String, Object>> records) {
        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", page.getTotalElements());
        data.put("page", page.getNumber());
        data.put("size", page.getSize());
        data.put("totalPages", page.getTotalPages());
        return data;
    }

    private Map<String, Object> countDataFileStatus() {
        long pathMissingCount = 0;
        long fileMissingCount = 0;
        int pageNo = 0;
        int pageSize = 500;
        Page<DataInfo> page;

        do {
            page = dataInfoRepository.findAll(PageRequest.of(pageNo, pageSize));
            for (DataInfo dataInfo : page.getContent()) {
                String status = getFileStatus(dataInfo.getDataPath());
                if (FILE_PATH_MISSING.equals(status)) {
                    pathMissingCount++;
                } else if (FILE_MISSING.equals(status)) {
                    fileMissingCount++;
                }
            }
            pageNo++;
        } while (page.hasNext());

        Map<String, Object> result = new HashMap<>();
        result.put("pathMissingCount", pathMissingCount);
        result.put("fileMissingCount", fileMissingCount);
        result.put("abnormalCount", pathMissingCount + fileMissingCount);
        return result;
    }

    private String getFileStatus(String path) {
        if (isBlank(path)) {
            return FILE_PATH_MISSING;
        }
        return new File(path).exists() ? FILE_OK : FILE_MISSING;
    }

    private String describeFileStatus(String status) {
        if (FILE_OK.equals(status)) {
            return "文件正常";
        }
        if (FILE_PATH_MISSING.equals(status)) {
            return "路径未记录";
        }
        if (FILE_MISSING.equals(status)) {
            return "文件缺失";
        }
        return "未知状态";
    }

    private String formatDataType(Integer type) {
        if (type == null) {
            return "未知类型";
        }
        return switch (type) {
            case 0 -> "公开数据";
            case 1 -> "本地上传";
            case 2 -> "行情数据";
            case 3 -> "指数成分股";
            case 4 -> "因子数据";
            case 5 -> "因子看板";
            default -> "未知类型";
        };
    }

    private List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }

        values.add(current.toString());
        return values;
    }

    private String removeUtf8Bom(String text) {
        if (text != null && text.startsWith("\uFEFF")) {
            return text.substring(1);
        }
        return text;
    }

    private String previewText(String text, int maxLength) {
        if (text == null) {
            return "";
        }

        String trimmed = text.trim();
        if (trimmed.length() <= maxLength) {
            return trimmed;
        }
        return trimmed.substring(0, maxLength) + "...";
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
        if (size > 100) {
            return 100;
        }
        return size;
    }

    private int normalizePreviewRows(Integer rows) {
        if (rows == null || rows <= 0) {
            return 50;
        }
        return Math.min(rows, 50);
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    private ApiResponse<?> forbidden() {
        return ApiResponse.fail(403, "仅管理员可访问");
    }
}
