<template>
  <div class="admin-page">
    <div class="page-title-row">
      <div>
        <h2>回测统计管理</h2>
        <p>分页查看全部回测任务</p>
      </div>
      <el-button :icon="Refresh" @click="loadBacktests">刷新</el-button>
    </div>

    <section class="table-section">
      <el-table v-loading="loading" :data="records" border style="width: 100%">
        <el-table-column prop="backtestId" label="ID" width="90" />
        <el-table-column prop="strategyId" label="策略ID" width="110" />
        <el-table-column prop="dataId" label="数据ID" width="110" />
        <el-table-column prop="time" label="时间" min-width="180" />
        <el-table-column prop="sy" label="策略收益" min-width="120" />
        <el-table-column prop="nsy" label="年化收益" min-width="120" />
        <el-table-column prop="hc" label="最大回撤" min-width="120" />
        <el-table-column prop="xp" label="夏普比率" min-width="120" />
        <el-table-column label="报告状态" min-width="120">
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

      <div class="pager">
        <el-pagination
          background
          layout="total, prev, pager, next, sizes"
          :total="total"
          :current-page="page + 1"
          :page-size="size"
          :page-sizes="[10, 20, 50, 100]"
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh, View } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '../../utils/request'
import { getAdminUserId } from '../../utils/admin'

const router = useRouter()
const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(0)
const size = ref(10)

const loadBacktests = async () => {
  loading.value = true
  try {
    const response = await request.get('/api/admin/backtests', {
      params: {
        admin_user_id: getAdminUserId(),
        page: page.value,
        size: size.value,
      },
    })
    const res = response.data
    if (res.code === 200 && res.success) {
      records.value = res.data?.records || []
      total.value = res.data?.total || 0
    } else {
      ElMessage.error(res.message || '获取回测列表失败')
    }
  } catch (error) {
    console.error('获取回测列表失败:', error)
    ElMessage.error('获取回测列表失败')
  } finally {
    loading.value = false
  }
}

const handlePageChange = (newPage) => {
  page.value = newPage - 1
  loadBacktests()
}

const handleSizeChange = (newSize) => {
  size.value = newSize
  page.value = 0
  loadBacktests()
}

const goDetail = (row) => {
  router.push(`/admin/backtests/${row.backtestId}`)
}

onMounted(loadBacktests)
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

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
