<template>
  <div class="admin-page">
    <div class="page-title-row">
      <div>
        <h2>讨论区管理</h2>
        <p>帖子和评论分页审核</p>
      </div>
      <el-button :icon="Refresh" @click="reloadCurrent">刷新</el-button>
    </div>

    <section class="table-section">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="帖子" name="posts">
          <el-table v-loading="postLoading" :data="posts" border style="width: 100%">
            <el-table-column prop="postId" label="ID" width="90" />
            <el-table-column prop="title" label="标题" min-width="180" />
            <el-table-column prop="userId" label="作者" min-width="120" />
            <el-table-column prop="contentPreview" label="正文摘要" min-width="260" />
            <el-table-column prop="commentCount" label="评论" width="90" />
            <el-table-column prop="likeCount" label="点赞" width="90" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'info'">
                  {{ row.statusText }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdTime" label="发布时间" min-width="180">
              <template #default="{ row }">{{ formatDateTime(row.createdTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button :icon="View" type="primary" size="small" @click="viewPost(row)">查看</el-button>
                <el-button :icon="Delete" type="danger" size="small" :disabled="row.status !== 1" @click="deletePost(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pager">
            <el-pagination
              background
              layout="total, prev, pager, next, sizes"
              :total="postTotal"
              :current-page="postPage + 1"
              :page-size="postSize"
              :page-sizes="[10, 20, 50, 100]"
              @current-change="handlePostPageChange"
              @size-change="handlePostSizeChange"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="评论" name="comments">
          <div class="toolbar">
            <el-input
              v-model="commentPostId"
              placeholder="按帖子ID筛选"
              clearable
              style="width: 180px"
              @keyup.enter="searchComments"
            />
            <el-button :icon="Search" type="primary" @click="searchComments">搜索</el-button>
          </div>

          <el-table v-loading="commentLoading" :data="comments" border style="width: 100%">
            <el-table-column prop="commentId" label="ID" width="90" />
            <el-table-column prop="postId" label="帖子ID" width="110" />
            <el-table-column prop="userId" label="用户" min-width="120" />
            <el-table-column prop="contentPreview" label="评论摘要" min-width="320" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'info'">
                  {{ row.statusText }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdTime" label="发布时间" min-width="180">
              <template #default="{ row }">{{ formatDateTime(row.createdTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button :icon="View" type="primary" size="small" @click="viewComment(row)">查看</el-button>
                <el-button :icon="Delete" type="danger" size="small" :disabled="row.status !== 1" @click="deleteComment(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pager">
            <el-pagination
              background
              layout="total, prev, pager, next, sizes"
              :total="commentTotal"
              :current-page="commentPage + 1"
              :page-size="commentSize"
              :page-sizes="[10, 20, 50, 100]"
              @current-change="handleCommentPageChange"
              @size-change="handleCommentSizeChange"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </section>

    <el-dialog v-model="postDialogVisible" title="帖子完整内容" width="720px">
      <div class="content-title">{{ postDetail.title }}</div>
      <div class="content-meta">
        <span>作者：{{ postDetail.userId }}</span>
        <span>帖子ID：{{ postDetail.postId }}</span>
        <span>{{ formatDateTime(postDetail.createdTime) }}</span>
      </div>
      <pre class="content-box">{{ postDetail.content }}</pre>
      <div v-if="postCode" class="code-title">策略代码</div>
      <pre v-if="postCode" class="code-box">{{ postCode }}</pre>
    </el-dialog>

    <el-dialog v-model="commentDialogVisible" title="评论完整内容" width="640px">
      <div class="content-meta">
        <span>评论ID：{{ commentDetail.commentId }}</span>
        <span>帖子ID：{{ commentDetail.postId }}</span>
        <span>用户：{{ commentDetail.userId }}</span>
      </div>
      <pre class="content-box">{{ commentDetail.content }}</pre>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { Delete, Refresh, Search, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '../../utils/request'
import { formatDateTime, getAdminUserId } from '../../utils/admin'

const activeTab = ref('posts')

const postLoading = ref(false)
const posts = ref([])
const postTotal = ref(0)
const postPage = ref(0)
const postSize = ref(10)

const commentLoading = ref(false)
const comments = ref([])
const commentTotal = ref(0)
const commentPage = ref(0)
const commentSize = ref(10)
const commentPostId = ref('')

const postDialogVisible = ref(false)
const commentDialogVisible = ref(false)
const postDetail = ref({})
const commentDetail = ref({})
const postCode = ref('')

const loadPosts = async () => {
  postLoading.value = true
  try {
    const response = await request.get('/api/admin/posts', {
      params: {
        admin_user_id: getAdminUserId(),
        page: postPage.value,
        size: postSize.value,
      },
    })
    const res = response.data
    if (res.code === 200 && res.success) {
      posts.value = res.data?.records || []
      postTotal.value = res.data?.total || 0
    } else {
      ElMessage.error(res.message || '获取帖子列表失败')
    }
  } catch (error) {
    console.error('获取帖子列表失败:', error)
    ElMessage.error('获取帖子列表失败')
  } finally {
    postLoading.value = false
  }
}

const loadComments = async () => {
  commentLoading.value = true
  try {
    const params = {
      admin_user_id: getAdminUserId(),
      page: commentPage.value,
      size: commentSize.value,
    }
    if (commentPostId.value) {
      params.post_id = Number(commentPostId.value)
    }

    const response = await request.get('/api/admin/comments', { params })
    const res = response.data
    if (res.code === 200 && res.success) {
      comments.value = res.data?.records || []
      commentTotal.value = res.data?.total || 0
    } else {
      ElMessage.error(res.message || '获取评论列表失败')
    }
  } catch (error) {
    console.error('获取评论列表失败:', error)
    ElMessage.error('获取评论列表失败')
  } finally {
    commentLoading.value = false
  }
}

const reloadCurrent = () => {
  if (activeTab.value === 'posts') {
    loadPosts()
  } else {
    loadComments()
  }
}

const handleTabChange = () => {
  reloadCurrent()
}

const handlePostPageChange = (newPage) => {
  postPage.value = newPage - 1
  loadPosts()
}

const handlePostSizeChange = (newSize) => {
  postSize.value = newSize
  postPage.value = 0
  loadPosts()
}

const handleCommentPageChange = (newPage) => {
  commentPage.value = newPage - 1
  loadComments()
}

const handleCommentSizeChange = (newSize) => {
  commentSize.value = newSize
  commentPage.value = 0
  loadComments()
}

const searchComments = () => {
  commentPage.value = 0
  loadComments()
}

const viewPost = async (row) => {
  try {
    const response = await request.get(`/api/admin/posts/${row.postId}`, {
      params: {
        admin_user_id: getAdminUserId(),
      },
    })
    const res = response.data
    if (res.code === 200 && res.success) {
      postDetail.value = res.data?.post || row
      postCode.value = res.data?.code || ''
      postDialogVisible.value = true
    } else {
      ElMessage.error(res.message || '获取帖子详情失败')
    }
  } catch (error) {
    console.error('获取帖子详情失败:', error)
    ElMessage.error('获取帖子详情失败')
  }
}

const viewComment = (row) => {
  commentDetail.value = row
  commentDialogVisible.value = true
}

const deletePost = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除该帖子吗？', '确认删除', {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
      type: 'warning',
    })

    const response = await request.delete(`/api/admin/posts/${row.postId}`, {
      params: {
        admin_user_id: getAdminUserId(),
      },
    })
    const res = response.data
    if (res.code === 200 && res.success) {
      ElMessage.success('删除成功')
      loadPosts()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    console.error('删除帖子失败:', error)
    ElMessage.error('删除失败')
  }
}

const deleteComment = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除该评论吗？', '确认删除', {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
      type: 'warning',
    })

    const response = await request.delete(`/api/admin/comments/${row.commentId}`, {
      params: {
        admin_user_id: getAdminUserId(),
      },
    })
    const res = response.data
    if (res.code === 200 && res.success) {
      ElMessage.success('删除成功')
      loadComments()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    console.error('删除评论失败:', error)
    ElMessage.error('删除失败')
  }
}

onMounted(loadPosts)
</script>

<style scoped>
.page-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

h2 {
  margin: 0;
  font-size: 24px;
}

p {
  margin: 6px 0 0;
  color: #697586;
  font-size: 13px;
}

.table-section {
  background: #ffffff;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
  padding: 16px;
}

.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.content-title {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 10px;
}

.content-meta {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  color: #697586;
  font-size: 13px;
  margin-bottom: 12px;
}

.content-box,
.code-box {
  white-space: pre-wrap;
  word-break: break-word;
  background: #f6f8fa;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
  padding: 12px;
  max-height: 360px;
  overflow: auto;
  font-family: Consolas, 'Courier New', monospace;
}

.code-title {
  margin: 14px 0 8px;
  font-weight: 600;
}
</style>
