<template>
  <div class="forum-me-page">
    <el-card shadow="never">
      <template #header>
        <div class="page-header">
          <span>我的讨论</span>
          <el-button @click="goForum">返回讨论区</el-button>
        </div>
      </template>

      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="我点赞的" name="likes" />
        <el-tab-pane label="我收藏的" name="favorites" />
      </el-tabs>

      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="请输入关键字"
          clearable
          style="width: 260px"
          @keyup.enter="searchList"
        />

        <el-select v-model="sortBy" style="width: 180px" @change="searchList">
          <el-option label="按最新发布" value="latest" />
          <el-option label="按最早发布" value="oldest" />
          <el-option label="按点赞数排序" value="like" />
          <el-option label="按收藏数排序" value="favorite" />
          <el-option label="按评论数排序" value="comment" />
        </el-select>

        <el-button type="primary" @click="searchList">搜索</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </div>

      <div v-if="records.length === 0" class="empty-box">
        <el-empty description="暂无数据" />
      </div>

      <div v-else class="post-list">
        <el-card
          v-for="item in records"
          :key="item.postId"
          class="post-card"
          shadow="hover"
        >
          <div class="post-main" @click="goDetail(item.postId)">
            <div class="post-title">{{ item.title }}</div>
            <div class="post-content">{{ item.content }}</div>
          </div>

          <div class="post-meta">
            <span>作者：{{ item.userId }}</span>
            <span>发布时间：{{ formatTime(item.createdTime) }}</span>
            <span>点赞：{{ item.likeCount }}</span>
            <span>收藏：{{ item.favoriteCount }}</span>
            <span>评论：{{ item.commentCount }}</span>
          </div>

          <div class="post-actions">
            <el-button type="success" size="small" @click="goDetail(item.postId)">
              查看详情
            </el-button>

            <el-button
              type="primary"
              size="small"
              :disabled="!item.reportPath"
              @click="downloadReport(item)"
            >
              下载报告
            </el-button>
          </div>
        </el-card>
      </div>

      <div class="pager">
        <el-pagination
          background
          layout="total, prev, pager, next, sizes"
          :total="total"
          :current-page="page + 1"
          :page-size="size"
          :page-sizes="[5, 10, 20, 50]"
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import fileDownload from 'js-file-download'
import request from '../utils/request'

const router = useRouter()

const activeTab = ref('likes')
const keyword = ref('')
const sortBy = ref('latest')
const page = ref(0)
const size = ref(10)
const total = ref(0)
const records = ref([])

const getUserId = () => {
  return sessionStorage.getItem('user_id') || sessionStorage.getItem('user')
}

const getList = async () => {
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录')
    return
  }

  const url =
    activeTab.value === 'likes'
      ? '/api/forum/me/likes'
      : '/api/forum/me/favorites'

  try {
    const response = await request.get(url, {
      params: {
        user_id: userId,
        keyword: keyword.value,
        sortBy: sortBy.value,
        page: page.value,
        size: size.value,
      },
    })

    const res = response.data
    if (res.code === 200 && res.success) {
      records.value = res.data?.records || []
      total.value = res.data?.total || 0
    } else {
      ElMessage.error(res.message || '获取列表失败')
    }
  } catch (error) {
    console.error('获取我的讨论失败:', error)
    ElMessage.error('获取我的讨论失败')
  }
}

const handleTabChange = () => {
  page.value = 0
  getList()
}

const searchList = () => {
  page.value = 0
  getList()
}

const resetSearch = () => {
  keyword.value = ''
  sortBy.value = 'latest'
  page.value = 0
  size.value = 10
  getList()
}

const handlePageChange = (newPage) => {
  page.value = newPage - 1
  getList()
}

const handleSizeChange = (newSize) => {
  size.value = newSize
  page.value = 0
  getList()
}

const goForum = () => {
  router.push('/forum')
}

const goDetail = (postId) => {
  router.push(`/forum/${postId}`)
}

const downloadReport = async (row) => {
  if (!row?.postId) {
    ElMessage.warning('帖子编号不存在')
    return
  }

  try {
    const response = await request.get(`/api/forum/posts/${row.postId}/report`, {
      responseType: 'arraybuffer',
    })

    const fileName = `帖子报告_${row.postId}.docx`
    fileDownload(response.data, fileName)
    ElMessage.success('下载成功')
  } catch (error) {
    console.error('下载帖子报告失败:', error)
    ElMessage.error('下载帖子报告失败')
  }
}

const formatTime = (time) => {
  if (!time) return ''
  return String(time).replace('T', ' ').substring(0, 19)
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.forum-me-page {
  padding: 16px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.empty-box {
  margin-top: 20px;
}

.post-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.post-card {
  width: 100%;
}

.post-main {
  cursor: pointer;
}

.post-title {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 10px;
  color: #222;
}

.post-content {
  color: #666;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
  margin-bottom: 12px;
}

.post-meta {
  display: flex;
  gap: 18px;
  flex-wrap: wrap;
  color: #909399;
  font-size: 13px;
  margin-bottom: 12px;
}

.post-actions {
  display: flex;
  gap: 10px;
}

.pager {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
