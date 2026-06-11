<template>
  <div class="admin-page">
    <div class="page-title-row">
      <div>
        <h2>用户管理</h2>
        <p>分页查看登录用户与角色</p>
      </div>
      <el-button :icon="Refresh" @click="loadUsers">刷新</el-button>
    </div>

    <section class="table-section">
      <el-table v-loading="loading" :data="records" border style="width: 100%">
        <el-table-column prop="userId" label="用户ID" min-width="180" />
        <el-table-column label="角色" width="140">
          <template #default="{ row }">
            <el-tag :type="row.role === 'ADMIN' ? 'danger' : 'info'">
              {{ row.role }}
            </el-tag>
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
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '../../utils/request'
import { getAdminUserId } from '../../utils/admin'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(0)
const size = ref(10)

const loadUsers = async () => {
  loading.value = true
  try {
    const response = await request.get('/api/admin/users', {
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
      ElMessage.error(res.message || '获取用户列表失败')
    }
  } catch (error) {
    console.error('获取用户列表失败:', error)
    ElMessage.error('获取用户列表失败')
  } finally {
    loading.value = false
  }
}

const handlePageChange = (newPage) => {
  page.value = newPage - 1
  loadUsers()
}

const handleSizeChange = (newSize) => {
  size.value = newSize
  page.value = 0
  loadUsers()
}

onMounted(loadUsers)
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
