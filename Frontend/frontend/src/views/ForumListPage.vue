<template>
  <div class="forum-page">
    <el-card shadow="never">
      <template #header>
        <div class="page-header">
          <span>讨论区</span>
          <div class="header-actions">
            <el-button type="primary" @click="goCreate">发帖</el-button>
            <el-button @click="goMyPage">我的讨论</el-button>
          </div>
        </div>
      </template>

      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="请输入标题或正文关键字"
          clearable
          style="width: 260px"
          @keyup.enter="searchPosts"
        />

        <el-select v-model="sortBy" style="width: 180px" @change="searchPosts">
          <el-option label="按最新发布" value="latest" />
          <el-option label="按最早发布" value="oldest" />
          <el-option label="按点赞数排序" value="like" />
          <el-option label="按收藏数排序" value="favorite" />
          <el-option label="按评论数排序" value="comment" />
        </el-select>

        <el-button type="primary" @click="searchPosts">搜索</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </div>

      <div v-if="records.length === 0" class="empty-box">
        <el-empty description="暂无帖子" />
      </div>

      <div v-else class="post-list">
        <el-card
          v-for="item in records"
          :key="item.postId"
          class="post-card"
          shadow="hover"
        >
          <div class="post-top">
            <div class="post-main" @click="goDetail(item.postId)">
              <div class="post-title">{{ item.title }}</div>
              <div class="post-content">{{ item.content }}</div>
            </div>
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

const keyword = ref('')
const sortBy = ref('latest')
const page = ref(0)
const size = ref(10)
const total = ref(0)
const records = ref([])

const getPosts = async () => {
  try {
    const response = await request.get('/api/forum/posts', {
      params: {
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
      ElMessage.error(res.message || '获取帖子列表失败')
    }
  } catch (error) {
    console.error('获取帖子列表失败:', error)
    ElMessage.error('获取帖子列表失败')
  }
}

const searchPosts = () => {
  page.value = 0
  getPosts()
}

const resetSearch = () => {
  keyword.value = ''
  sortBy.value = 'latest'
  page.value = 0
  size.value = 10
  getPosts()
}

const handlePageChange = (newPage) => {
  page.value = newPage - 1
  getPosts()
}

const handleSizeChange = (newSize) => {
  size.value = newSize
  page.value = 0
  getPosts()
}

const goCreate = () => {
  router.push('/forum/create')
}

const goMyPage = () => {
  router.push('/forum/me')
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
  getPosts()
})
</script>

<style scoped>
.forum-page {
  padding: 16px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-actions {
  display: flex;
  gap: 10px;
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

.post-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.post-main {
  flex: 1;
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
