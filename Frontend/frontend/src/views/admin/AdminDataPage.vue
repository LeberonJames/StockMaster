<template>
  <div class="admin-page">
    <div class="page-title-row">
      <div>
        <h2>数据文件管理</h2>
        <p>异常口径为 data_path 未记录或对应文件不存在</p>
      </div>
      <el-button :icon="Refresh" @click="loadData">刷新</el-button>
    </div>

    <section class="table-section">
      <el-table v-loading="loading" :data="records" border style="width: 100%">
        <el-table-column prop="dataId" label="ID" width="90" />
        <el-table-column prop="dataName" label="数据名称" min-width="180" />
        <el-table-column prop="userId" label="用户" min-width="120" />
        <el-table-column prop="dataTypeText" label="类型" min-width="120" />
        <el-table-column prop="dataSource" label="来源" min-width="110" />
        <el-table-column prop="tsCode" label="代码" min-width="130" />
        <el-table-column prop="fileName" label="文件名" min-width="170" />
        <el-table-column prop="createTime" label="创建时间" min-width="180">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="文件状态" min-width="120">
          <template #default="{ row }">
            <el-tag :type="row.fileExists ? 'success' : 'danger'">
              {{ row.fileStatusText }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button :icon="View" type="primary" size="small" :disabled="!row.fileExists" @click="openPreview(row)">
              预览
            </el-button>
            <el-button :icon="Download" type="success" size="small" :disabled="!row.fileExists" @click="download(row)">
              下载
            </el-button>
            <el-button :icon="Delete" type="danger" size="small" @click="deleteData(row)">
              删除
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

    <el-dialog v-model="previewVisible" title="数据预览" width="86%" top="5vh">
      <div class="preview-meta">
        <span>{{ previewData.dataName }}</span>
        <el-tag>{{ previewData.fileStatusText }}</el-tag>
        <span>前 {{ previewRows.length }} 行</span>
      </div>
      <el-table :data="previewRows" border height="460" style="width: 100%">
        <el-table-column type="index" label="#" width="70" />
        <el-table-column
          v-for="(header, index) in previewColumns"
          :key="`${header}-${index}`"
          :label="header || `列${index + 1}`"
          min-width="140"
        >
          <template #default="{ row }">
            <span class="cell-text">{{ row.values[index] }}</span>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Delete, Download, Refresh, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import fileDownload from 'js-file-download'
import request from '../../utils/request'
import { formatDateTime, getAdminUserId } from '../../utils/admin'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(0)
const size = ref(10)

const previewVisible = ref(false)
const previewData = ref({})
const previewHeaders = ref([])
const previewRows = ref([])

const previewColumns = computed(() => {
  if (previewHeaders.value.length > 0) {
    return previewHeaders.value
  }

  const first = previewRows.value[0]?.values || []
  return first.map((_, index) => `列${index + 1}`)
})

const loadData = async () => {
  loading.value = true
  try {
    const response = await request.get('/api/admin/data', {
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
      ElMessage.error(res.message || '获取数据列表失败')
    }
  } catch (error) {
    console.error('获取数据列表失败:', error)
    ElMessage.error('获取数据列表失败')
  } finally {
    loading.value = false
  }
}

const handlePageChange = (newPage) => {
  page.value = newPage - 1
  loadData()
}

const handleSizeChange = (newSize) => {
  size.value = newSize
  page.value = 0
  loadData()
}

const openPreview = async (row) => {
  try {
    const response = await request.get(`/api/admin/data/${row.dataId}/preview`, {
      params: {
        admin_user_id: getAdminUserId(),
        rows: 50,
      },
    })
    const res = response.data
    if (res.code === 200 && res.success) {
      previewData.value = res.data?.data || row
      previewHeaders.value = res.data?.headers || []
      previewRows.value = (res.data?.rows || []).map((values) => ({ values }))
      previewVisible.value = true
    } else {
      ElMessage.error(res.message || '预览失败')
    }
  } catch (error) {
    console.error('预览失败:', error)
    ElMessage.error('预览失败')
  }
}

const download = async (row) => {
  try {
    const response = await request.get(`/api/admin/data/${row.dataId}/download`, {
      params: {
        admin_user_id: getAdminUserId(),
      },
      responseType: 'arraybuffer',
    })
    fileDownload(response.data, row.fileName || `data_${row.dataId}.csv`)
    ElMessage.success('下载成功')
  } catch (error) {
    console.error('下载失败:', error)
    ElMessage.error('下载失败')
  }
}

const deleteData = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除该数据文件及记录吗？', '确认删除', {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
      type: 'warning',
    })

    const response = await request.delete(`/api/admin/data/${row.dataId}`, {
      params: {
        admin_user_id: getAdminUserId(),
      },
    })
    const res = response.data
    if (res.code === 200 && res.success) {
      ElMessage.success('删除成功')
      loadData()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    console.error('删除失败:', error)
    ElMessage.error('删除失败')
  }
}

onMounted(loadData)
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

.preview-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  color: #4b5563;
}

.cell-text {
  white-space: nowrap;
}
</style>
