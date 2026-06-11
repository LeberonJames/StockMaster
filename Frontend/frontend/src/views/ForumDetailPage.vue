<template>
  <div class="forum-detail-page">
    <el-card shadow="never" v-if="post">
      <template #header>
        <div class="page-header">
          <span>帖子详情</span>
          <div class="header-actions">
            <el-button @click="goBack">返回</el-button>
          </div>
        </div>
      </template>

      <div class="post-title">{{ post.title }}</div>

      <div class="post-meta">
        <span>作者：{{ post.userId }}</span>
        <span>发布时间：{{ formatTime(post.createdTime) }}</span>
        <span>点赞：{{ post.likeCount }}</span>
        <span>收藏：{{ post.favoriteCount }}</span>
        <span>评论：{{ post.commentCount }}</span>
      </div>

      <div class="post-content">{{ post.content }}</div>

      <el-divider content-position="left">策略代码</el-divider>
      <div class="code-box">{{ code }}</div>

      <el-divider content-position="left">操作</el-divider>
      <div class="action-bar">
        <el-button type="primary" @click="downloadReport" :disabled="!post.reportPath">
          下载报告
        </el-button>

        <el-button
          v-if="!liked"
          type="success"
          @click="handleLike"
        >
          点赞
        </el-button>
        <el-button
          v-else
          type="warning"
          @click="handleUnlike"
        >
          取消点赞
        </el-button>

        <el-button
          v-if="!favorited"
          type="success"
          @click="handleFavorite"
        >
          收藏
        </el-button>
        <el-button
          v-else
          type="warning"
          @click="handleUnfavorite"
        >
          取消收藏
        </el-button>
      </div>

      <el-divider content-position="left">发表评论</el-divider>
      <div class="comment-editor">
        <el-input
          v-model="commentContent"
          type="textarea"
          :rows="4"
          placeholder="请输入评论内容"
        />
        <div class="comment-submit">
          <el-button type="primary" @click="submitComment">发表评论</el-button>
        </div>
      </div>

      <el-divider content-position="left">评论列表</el-divider>

      <div v-if="comments.length === 0" class="empty-box">
        <el-empty description="暂无评论" />
      </div>

      <div v-else class="comment-list">
        <el-card
          v-for="item in comments"
          :key="item.commentId"
          class="comment-card"
          shadow="never"
        >
          <div class="comment-top">
            <span class="comment-user">{{ item.userId }}</span>
            <span class="comment-time">{{ formatTime(item.createdTime) }}</span>
          </div>
          <div class="comment-content">{{ item.content }}</div>
        </el-card>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import fileDownload from 'js-file-download'
import request from '../utils/request'

const route = useRoute()
const router = useRouter()

const postId = route.params.postId
const post = ref(null)
const code = ref('')
const comments = ref([])
const liked = ref(false)
const favorited = ref(false)
const commentContent = ref('')

const getUserId = () => {
  return sessionStorage.getItem('user_id') || sessionStorage.getItem('user')
}

const goBack = () => {
  router.back()
}

const getDetail = async () => {
  try {
    const response = await request.get(`/api/forum/posts/${postId}`, {
      params: {
        user_id: getUserId(),
      },
    })

    const res = response.data
    if (res.code === 200 && res.success) {
      post.value = res.data?.post || null
      code.value = res.data?.code || ''
      comments.value = res.data?.comments || []
      liked.value = !!res.data?.liked
      favorited.value = !!res.data?.favorited
    } else {
      ElMessage.error(res.message || '获取帖子详情失败')
    }
  } catch (error) {
    console.error('获取帖子详情失败:', error)
    ElMessage.error('获取帖子详情失败')
  }
}

const downloadReport = async () => {
  if (!post.value?.postId) {
    ElMessage.warning('帖子不存在')
    return
  }

  try {
    const response = await request.get(`/api/forum/posts/${post.value.postId}/report`, {
      responseType: 'arraybuffer',
    })

    const fileName = `帖子报告_${post.value.postId}.docx`
    fileDownload(response.data, fileName)
    ElMessage.success('下载成功')
  } catch (error) {
    console.error('下载帖子报告失败:', error)
    ElMessage.error('下载帖子报告失败')
  }
}

const handleLike = async () => {
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    const response = await request.post(`/api/forum/posts/${postId}/like`, null, {
      params: {
        user_id: userId,
      },
    })

    const res = response.data
    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '点赞成功')
      getDetail()
    } else {
      ElMessage.error(res.message || '点赞失败')
    }
  } catch (error) {
    console.error('点赞失败:', error)
    ElMessage.error('点赞失败')
  }
}

const handleUnlike = async () => {
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    const response = await request.delete(`/api/forum/posts/${postId}/like`, {
      params: {
        user_id: userId,
      },
    })

    const res = response.data
    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '取消点赞成功')
      getDetail()
    } else {
      ElMessage.error(res.message || '取消点赞失败')
    }
  } catch (error) {
    console.error('取消点赞失败:', error)
    ElMessage.error('取消点赞失败')
  }
}

const handleFavorite = async () => {
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    const response = await request.post(`/api/forum/posts/${postId}/favorite`, null, {
      params: {
        user_id: userId,
      },
    })

    const res = response.data
    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '收藏成功')
      getDetail()
    } else {
      ElMessage.error(res.message || '收藏失败')
    }
  } catch (error) {
    console.error('收藏失败:', error)
    ElMessage.error('收藏失败')
  }
}

const handleUnfavorite = async () => {
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    const response = await request.delete(`/api/forum/posts/${postId}/favorite`, {
      params: {
        user_id: userId,
      },
    })

    const res = response.data
    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '取消收藏成功')
      getDetail()
    } else {
      ElMessage.error(res.message || '取消收藏失败')
    }
  } catch (error) {
    console.error('取消收藏失败:', error)
    ElMessage.error('取消收藏失败')
  }
}

const submitComment = async () => {
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录')
    return
  }

  if (!commentContent.value || !commentContent.value.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }

  try {
    const response = await request.post(`/api/forum/posts/${postId}/comments`, {
      userId: userId,
      content: commentContent.value.trim(),
      parentCommentId: null,
    })

    const res = response.data
    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '评论成功')
      commentContent.value = ''
      getDetail()
    } else {
      ElMessage.error(res.message || '评论失败')
    }
  } catch (error) {
    console.error('评论失败:', error)
    ElMessage.error('评论失败')
  }
}

const formatTime = (time) => {
  if (!time) return ''
  return String(time).replace('T', ' ').substring(0, 19)
}

onMounted(() => {
  getDetail()
})
</script>

<style scoped>
.forum-detail-page {
  padding: 16px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.post-title {
  font-size: 24px;
  font-weight: 700;
  margin-bottom: 16px;
  color: #222;
}

.post-meta {
  display: flex;
  gap: 18px;
  flex-wrap: wrap;
  color: #909399;
  font-size: 13px;
  margin-bottom: 18px;
}

.post-content {
  line-height: 1.9;
  white-space: pre-wrap;
  word-break: break-word;
  color: #333;
}

.code-box {
  background: #0b0b0b;
  color: #d7f9d1;
  padding: 12px;
  border-radius: 6px;
  font-family: Consolas, Monaco, monospace;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.8;
}

.action-bar {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.comment-editor {
  margin-top: 10px;
}

.comment-submit {
  margin-top: 10px;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.comment-card {
  width: 100%;
}

.comment-top {
  display: flex;
  justify-content: space-between;
  margin-bottom: 10px;
}

.comment-user {
  font-weight: 600;
  color: #333;
}

.comment-time {
  color: #999;
  font-size: 13px;
}

.comment-content {
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
}

.empty-box {
  margin-top: 20px;
}
</style>
