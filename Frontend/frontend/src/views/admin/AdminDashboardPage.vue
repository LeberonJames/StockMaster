<template>
  <div class="admin-page">
    <div class="page-title-row">
      <div>
        <h2>管理员首页</h2>
        <p>系统统计与最近回测</p>
      </div>
      <el-button :icon="Refresh" @click="loadAll">刷新</el-button>
    </div>

    <div class="stat-grid">
      <div class="stat-item">
        <span>用户数</span>
        <strong>{{ formatNumber(stats.userCount) }}</strong>
      </div>
      <div class="stat-item">
        <span>回测任务</span>
        <strong>{{ formatNumber(stats.backtestCount) }}</strong>
      </div>
      <div class="stat-item">
        <span>数据文件</span>
        <strong>{{ formatNumber(stats.dataCount) }}</strong>
      </div>
      <div class="stat-item warning">
        <span>数据异常</span>
        <strong>{{ formatNumber(stats.dataAbnormalCount) }}</strong>
      </div>
      <div class="stat-item">
        <span>帖子数</span>
        <strong>{{ formatNumber(stats.postCount) }}</strong>
      </div>
      <div class="stat-item">
        <span>评论数</span>
        <strong>{{ formatNumber(stats.commentCount) }}</strong>
      </div>
    </div>

    <div class="quality-row">
      <el-alert
        :closable="false"
        type="warning"
        show-icon
        :title="`当前异常口径：路径未记录 ${stats.dataPathMissingCount || 0} 条，文件缺失 ${stats.dataFileMissingCount || 0} 条`"
      />
    </div>

    <section class="table-section">
      <div class="section-title">最近回测</div>
      <el-table v-loading="loading" :data="recentBacktests" border style="width: 100%">
        <el-table-column prop="backtestId" label="ID" width="90" />
        <el-table-column prop="strategyId" label="策略ID" width="110" />
        <el-table-column prop="dataId" label="数据ID" width="110" />
        <el-table-column prop="time" label="时间" min-width="180" />
        <el-table-column prop="sy" label="收益" min-width="110" />
        <el-table-column prop="nsy" label="年化" min-width="110" />
        <el-table-column prop="hc" label="最大回撤" min-width="120" />
        <el-table-column label="报告" min-width="110">
          <template #default="{ row }">
            <el-tag :type="row.reportExists ? 'success' : 'danger'">
              {{ row.reportStatusText }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button :icon="View" type="primary" size="small" @click="goDetail(row)">
              详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh, View } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '../../utils/request'
import { formatNumber, getAdminUserId } from '../../utils/admin'

const router = useRouter()
const loading = ref(false)
const stats = ref({})
const recentBacktests = ref([])

const adminParams = () => ({ admin_user_id: getAdminUserId() })

const loadStats = async () => {
  const response = await request.get('/api/admin/statistics', {
    params: adminParams(),
  })
  const res = response.data
  if (res.code === 200 && res.success) {
    stats.value = res.data || {}
  } else {
    ElMessage.error(res.message || '获取统计失败')
  }
}

const loadRecent = async () => {
  const response = await request.get('/api/admin/backtests/recent', {
    params: {
      ...adminParams(),
      size: 8,
    },
  })
  const res = response.data
  if (res.code === 200 && res.success) {
    recentBacktests.value = res.data?.records || []
  } else {
    ElMessage.error(res.message || '获取最近回测失败')
  }
}

const loadAll = async () => {
  loading.value = true
  try {
    await Promise.all([loadStats(), loadRecent()])
  } catch (error) {
    console.error('加载管理员首页失败:', error)
    ElMessage.error('加载管理员首页失败')
  } finally {
    loading.value = false
  }
}

const goDetail = (row) => {
  router.push(`/admin/backtests/${row.backtestId}`)
}

onMounted(loadAll)
</script>

<style scoped>
.admin-page {
  color: #1f2d3d;
}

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
  font-weight: 600;
}

p {
  margin: 6px 0 0;
  color: #697586;
  font-size: 13px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(130px, 1fr));
  gap: 12px;
}

.stat-item {
  background: #ffffff;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
  padding: 16px;
  min-height: 92px;
  box-sizing: border-box;
}

.stat-item span {
  display: block;
  color: #697586;
  font-size: 13px;
}

.stat-item strong {
  display: block;
  margin-top: 14px;
  font-size: 28px;
  font-weight: 700;
}

.stat-item.warning strong {
  color: #c45656;
}

.quality-row {
  margin: 14px 0;
}

.table-section {
  background: #ffffff;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
  padding: 16px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 12px;
}

@media screen and (max-width: 1200px) {
  .stat-grid {
    grid-template-columns: repeat(3, minmax(130px, 1fr));
  }
}

@media screen and (max-width: 700px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(130px, 1fr));
  }
}
</style>
