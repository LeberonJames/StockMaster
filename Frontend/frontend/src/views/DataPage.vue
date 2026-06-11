<template>
  <div>
    <Manage />

    <div id="Data">
      <div class="page-header">
        <div>
          <p id="title">数据中心</p>
          <p class="subtitle">
            支持本地 CSV 上传、行情下载、指数成分股下载和因子数据下载
          </p>
        </div>

        <div class="header-actions">
          <el-button type="primary" @click="uploadData">上传 CSV</el-button>
          <el-button type="success" @click="openJqPriceDialog">下载行情</el-button>
          <el-button type="warning" @click="openJqIndexDialog">下载指数成分股</el-button>
          <el-button type="info" @click="openJqFactorDialog">下载因子数据</el-button>
        </div>
      </div>

      <el-divider />

      <el-table :data="tableData" border style="width: 100%">
        <el-table-column prop="data_name" label="数据名称" min-width="180" />
        <el-table-column prop="data_source" label="数据来源" min-width="110" />
        <el-table-column prop="data_type_text" label="数据类型" min-width="130" />
        <el-table-column prop="ts_code" label="股票/指数代码" min-width="150" />
        <el-table-column prop="start_time" label="起始时间" min-width="140" />
        <el-table-column prop="end_time" label="终止时间" min-width="140" />
        <el-table-column prop="file_name" label="文件名" min-width="180" />
        <el-table-column prop="create_time" label="创建时间" min-width="180" />

        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button
              :disabled="row.data_id == null"
              type="primary"
              size="small"
              @click="download(row)"
            >
              下载
            </el-button>

            <el-button
              :disabled="row.data_type === 0"
              type="danger"
              size="small"
              @click="deleteThis(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 上传本地 CSV -->
      <el-dialog
        v-model="showModal"
        title="上传本地 CSV 数据"
        width="500px"
        :close-on-click-modal="false"
      >
        <el-form :model="uploadParam" label-width="90px">
          <el-form-item label="数据名称">
            <el-input v-model="uploadParam.data_name" placeholder="请输入数据名称" />
          </el-form-item>

          <el-form-item label="起始时间">
            <el-date-picker
              v-model="uploadParam.start_time"
              type="month"
              placeholder="选择年月"
              format="YYYY-MM"
              value-format="YYYY-MM"
              style="width: 200px"
            />
          </el-form-item>

          <el-form-item label="结束时间">
            <el-date-picker
              v-model="uploadParam.end_time"
              type="month"
              placeholder="选择年月"
              format="YYYY-MM"
              value-format="YYYY-MM"
              style="width: 200px"
            />
          </el-form-item>

          <el-form-item label="选择文件">
            <el-upload
              ref="uploadRef"
              :auto-upload="false"
              :limit="1"
              :on-change="handleFileChange"
              :on-remove="handleFileRemove"
              accept=".csv"
            >
              <el-button type="primary">选择 CSV 文件</el-button>
              <template #tip>
                <div class="upload-tip">只能上传 .csv 文件</div>
              </template>
            </el-upload>
          </el-form-item>
        </el-form>

        <template #footer>
          <el-button @click="cancel">取消</el-button>
          <el-button type="primary" @click="submitUpload">确定上传</el-button>
        </template>
      </el-dialog>

      <!--行情下载 -->
      <el-dialog
        v-model="jqPriceDialogVisible"
        title="行情数据下载"
        width="520px"
        :close-on-click-modal="false"
      >
        <el-form :model="jqPriceForm" label-width="100px">
          <el-form-item label="数据名称">
            <el-input v-model="jqPriceForm.data_name" placeholder="例如：平安银行日频行情" />
          </el-form-item>

          <el-form-item label="股票代码">
            <el-input v-model="jqPriceForm.ts_code" placeholder="例如：000001.XSHE" />
          </el-form-item>

          <el-form-item label="开始日期">
            <el-date-picker
              v-model="jqPriceForm.start_date"
              type="date"
              placeholder="选择开始日期"
              value-format="YYYY-MM-DD"
              style="width: 200px"
            />
          </el-form-item>

          <el-form-item label="结束日期">
            <el-date-picker
              v-model="jqPriceForm.end_date"
              type="date"
              placeholder="选择结束日期"
              value-format="YYYY-MM-DD"
              style="width: 200px"
            />
          </el-form-item>
        </el-form>

        <template #footer>
          <el-button @click="jqPriceDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="jqLoading" @click="downloadJqPrice">
            下载
          </el-button>
        </template>
      </el-dialog>

      <!-- 指数成分股下载 -->
      <el-dialog
        v-model="jqIndexDialogVisible"
        title="下载指数成分股"
        width="520px"
        :close-on-click-modal="false"
      >
        <el-form :model="jqIndexForm" label-width="100px">
          <el-form-item label="数据名称">
            <el-input v-model="jqIndexForm.data_name" placeholder="例如：沪深300成分股" />
          </el-form-item>

          <el-form-item label="指数代码">
            <el-input v-model="jqIndexForm.index_code" placeholder="例如：000300.XSHG" />
          </el-form-item>

          <el-form-item label="日期">
            <el-date-picker
              v-model="jqIndexForm.date"
              type="date"
              placeholder="选择日期"
              value-format="YYYY-MM-DD"
              style="width: 200px"
            />
          </el-form-item>
        </el-form>

        <template #footer>
          <el-button @click="jqIndexDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="jqLoading" @click="downloadJqIndex">
            下载
          </el-button>
        </template>
      </el-dialog>

      <!-- 因子数据下载 -->
      <el-dialog
        v-model="jqFactorDialogVisible"
        title="下载因子数据"
        width="580px"
        :close-on-click-modal="false"
      >
        <el-form :model="jqFactorForm" label-width="110px">
          <el-form-item label="数据名称">
            <el-input v-model="jqFactorForm.data_name" placeholder="例如：沪深300因子数据" />
          </el-form-item>

          <el-form-item label="股票池">
            <el-input v-model="jqFactorForm.stock_pool" placeholder="例如：000300.XSHG" />
          </el-form-item>

          <el-form-item label="股票列表">
            <el-input
              v-model="jqFactorForm.stocks"
              placeholder="可选，例如：000001.XSHE,000002.XSHE"
            />
          </el-form-item>

          <el-form-item label="因子名称">
            <el-input
              v-model="jqFactorForm.factors"
              placeholder="例如：market_cap,pe_ratio,pb_ratio"
            />
          </el-form-item>

          <el-form-item label="开始日期">
            <el-date-picker
              v-model="jqFactorForm.start_date"
              type="date"
              placeholder="选择开始日期"
              value-format="YYYY-MM-DD"
              style="width: 200px"
            />
          </el-form-item>

          <el-form-item label="结束日期">
            <el-date-picker
              v-model="jqFactorForm.end_date"
              type="date"
              placeholder="选择结束日期"
              value-format="YYYY-MM-DD"
              style="width: 200px"
            />
          </el-form-item>
        </el-form>

        <template #footer>
          <el-button @click="jqFactorDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="jqLoading" @click="downloadJqFactor">
            下载
          </el-button>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import fileDownload from 'js-file-download'
import request from '../utils/request'
import Manage from '../components/ManagePage.vue'

const router = useRouter()

const showModal = ref(false)
const tableData = ref([])
const uploadRef = ref()
const selectedFile = ref(null)

const jqLoading = ref(false)
const jqPriceDialogVisible = ref(false)
const jqIndexDialogVisible = ref(false)
const jqFactorDialogVisible = ref(false)

const uploadParam = reactive({
  user_id: '',
  data_name: '',
  start_time: '',
  end_time: '',
})

const jqPriceForm = reactive({
  data_name: '平安银行日频行情',
  ts_code: '000001.XSHE',
  start_date: '2025-01-27',
  end_date: '2025-02-28',
})

const jqIndexForm = reactive({
  data_name: '沪深300成分股',
  index_code: '000300.XSHG',
  date: '2025-02-28',
})

const jqFactorForm = reactive({
  data_name: '沪深300市值PE因子数据',
  stock_pool: '000300.XSHG',
  stocks: '',
  factors: 'market_cap,pe_ratio,pb_ratio',
  start_date: '2025-01-27',
  end_date: '2025-02-28',
})

const getUserId = () => {
  return sessionStorage.getItem('user_id') || localStorage.getItem('user_id') || localStorage.getItem('userId')
}

const formatDataType = (type) => {
  if (type === 0 || type === '0') return '公开数据'
  if (type === 1 || type === '1') return '本地上传'
  if (type === 2 || type === '2') return '行情数据'
  if (type === 3 || type === '3') return '指数成分股'
  if (type === 4 || type === '4') return '因子数据'
  if (type === 5 || type === '5') return '因子看板'
  return '未知类型'
}

const normalizeDataItem = (item) => {
  return {
    data_id: item.data_id ?? item.dataId,
    data_name: item.data_name ?? item.dataName,
    data_type: item.data_type ?? item.dataType,
    data_source: item.data_source ?? item.dataSource ?? 'UPLOAD',
    ts_code: item.ts_code ?? item.tsCode ?? '',
    file_name: item.file_name ?? item.fileName ?? '',
    create_time: item.create_time ?? item.createTime ?? '',
    start_time: item.start_time ?? item.startTime,
    end_time: item.end_time ?? item.endTime,
  }
}

const resetUploadForm = () => {
  uploadParam.data_name = ''
  uploadParam.start_time = ''
  uploadParam.end_time = ''
  selectedFile.value = null

  if (uploadRef.value) {
    uploadRef.value.clearFiles()
  }
}

const getData = async () => {
  const userId = getUserId()

  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  try {
    const response = await request.get('/api/data', {
      params: {
        user_id: userId,
      },
    })

    const res = response.data
    console.log('数据列表返回：', res)

    if (res.code === 200 && res.success) {
      const list = res.data?.datas || []

      tableData.value = list.map((raw) => {
        const item = normalizeDataItem(raw)
        return {
          ...item,
          data_type_text: formatDataType(item.data_type),
        }
      })
    } else {
      ElMessage.error(res.message || '获取数据失败')
    }
  } catch (error) {
    console.error('获取数据失败:', error)
    ElMessage.error('出现未知错误，请重试')
  }
}

const uploadData = () => {
  const userId = getUserId()

  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  uploadParam.user_id = userId
  showModal.value = true
}

const openJqPriceDialog = () => {
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }
  jqPriceDialogVisible.value = true
}

const openJqIndexDialog = () => {
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }
  jqIndexDialogVisible.value = true
}

const openJqFactorDialog = () => {
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }
  jqFactorDialogVisible.value = true
}

const cancel = () => {
  showModal.value = false
  resetUploadForm()
  ElMessage.info('取消上传')
}

const handleFileChange = (uploadFile) => {
  const rawFile = uploadFile.raw

  if (!rawFile) {
    selectedFile.value = null
    return
  }

  if (!rawFile.name.toLowerCase().endsWith('.csv')) {
    ElMessage.error('只能上传 CSV 文件')
    selectedFile.value = null
    uploadRef.value?.clearFiles()
    return
  }

  selectedFile.value = rawFile
}

const handleFileRemove = () => {
  selectedFile.value = null
}

const submitUpload = async () => {
  if (!uploadParam.data_name.trim()) {
    ElMessage.warning('请输入数据名称')
    return
  }

  if (!uploadParam.start_time) {
    ElMessage.warning('请选择起始时间')
    return
  }

  if (!uploadParam.end_time) {
    ElMessage.warning('请选择结束时间')
    return
  }

  if (!selectedFile.value) {
    ElMessage.warning('请选择 CSV 文件')
    return
  }

  const userId = getUserId()

  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  const formData = new FormData()
  formData.append('user_id', userId)
  formData.append('data_name', uploadParam.data_name)
  formData.append('start_time', uploadParam.start_time)
  formData.append('end_time', uploadParam.end_time)
  formData.append('file', selectedFile.value)

  try {
    const response = await request.post('/api/data/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    })

    const res = response.data
    console.log('上传数据返回：', res)

    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '上传成功')
      showModal.value = false
      resetUploadForm()
      await getData()
    } else {
      ElMessage.error(res.message || '上传失败')
    }
  } catch (error) {
    console.error('上传失败:', error)
    ElMessage.error('上传失败，请检查后端')
  }
}

const downloadJqPrice = async () => {
  const userId = getUserId()

  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  if (!jqPriceForm.ts_code || !jqPriceForm.start_date || !jqPriceForm.end_date) {
    ElMessage.warning('请填写股票代码和日期范围')
    return
  }

  jqLoading.value = true

  try {
    const response = await request.post('/api/data/jq/price', {
      user_id: userId,
      data_name: jqPriceForm.data_name,
      ts_code: jqPriceForm.ts_code,
      start_date: jqPriceForm.start_date,
      end_date: jqPriceForm.end_date,
    })

    const res = response.data

    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '行情数据下载成功')
      jqPriceDialogVisible.value = false
      await getData()
    } else {
      ElMessage.error(res.message || '行情数据下载失败')
    }
  } catch (error) {
    console.error('行情数据下载失败:', error)
    ElMessage.error('行情数据下载失败，请检查后端')
  } finally {
    jqLoading.value = false
  }
}

const downloadJqIndex = async () => {
  const userId = getUserId()

  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  if (!jqIndexForm.index_code || !jqIndexForm.date) {
    ElMessage.warning('请填写指数代码和日期')
    return
  }

  jqLoading.value = true

  try {
    const response = await request.post('/api/data/jq/index-components', {
      user_id: userId,
      data_name: jqIndexForm.data_name,
      index_code: jqIndexForm.index_code,
      date: jqIndexForm.date,
    })

    const res = response.data

    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '指数成分股下载成功')
      jqIndexDialogVisible.value = false
      await getData()
    } else {
      ElMessage.error(res.message || '指数成分股下载失败')
    }
  } catch (error) {
    console.error('指数成分股下载失败:', error)
    ElMessage.error('指数成分股下载失败，请检查后端')
  } finally {
    jqLoading.value = false
  }
}

const downloadJqFactor = async () => {
  const userId = getUserId()

  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  if (!jqFactorForm.factors || !jqFactorForm.start_date || !jqFactorForm.end_date) {
    ElMessage.warning('请填写因子名称和日期范围')
    return
  }

  jqLoading.value = true

  try {
    const response = await request.post('/api/data/jq/factor', {
      user_id: userId,
      data_name: jqFactorForm.data_name,
      stock_pool: jqFactorForm.stock_pool,
      stocks: jqFactorForm.stocks,
      factors: jqFactorForm.factors,
      start_date: jqFactorForm.start_date,
      end_date: jqFactorForm.end_date,
    })

    const res = response.data

    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '因子数据下载成功')
      jqFactorDialogVisible.value = false
      await getData()
    } else {
      ElMessage.error(res.message || '因子数据下载失败')
    }
  } catch (error) {
    console.error('因子数据下载失败:', error)
    ElMessage.error('因子数据下载失败，请检查后端')
  } finally {
    jqLoading.value = false
  }
}

const download = async (row) => {
  if (!row.data_id) {
    ElMessage.warning('数据编号不存在')
    return
  }

  try {
    const response = await request.get(`/api/data/${row.data_id}/download`, {
      responseType: 'arraybuffer',
    })

    const fileName = row.file_name || `${row.data_name || 'data'}.csv`
    fileDownload(response.data, fileName)

    ElMessage.success('下载成功')
  } catch (error) {
    console.error('下载失败:', error)
    ElMessage.error('下载失败，请稍后重试')
  }
}

const deleteThis = async (row) => {
  if (!row.data_id) {
    ElMessage.warning('数据编号不存在')
    return
  }

  try {
    await ElMessageBox.confirm('确定要删除该数据集吗？', '确认删除', {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
      type: 'warning',
    })

    const response = await request.delete(`/api/data/${row.data_id}`)
    const res = response.data

    console.log('删除数据返回：', res)

    if (res.code === 200 && res.success) {
      ElMessage.success('删除成功')
      tableData.value = tableData.value.filter((item) => item.data_id !== row.data_id)
    } else {
      ElMessage.error(res.message || '删除失败，请稍后重试')
    }
  } catch (error) {
    if (error === 'cancel' || error === 'close') {
      ElMessage.info('已取消删除')
      return
    }

    console.error('删除失败:', error)
    ElMessage.error('删除失败，请稍后重试')
  }
}

onMounted(() => {
  getData()
})
</script>

<style scoped>
#Data {
  width: 94%;
  max-width: 1400px;
  display: block;
  margin: 30px auto;
  text-align: left;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.header-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

#title {
  text-align: left;
  font-size: 28px;
  font-weight: 500;
  margin: 0;
}

.subtitle {
  margin-top: 6px;
  color: #909399;
  font-size: 14px;
}

.upload-tip {
  color: #909399;
  font-size: 12px;
  margin-top: 6px;
}

@media screen and (max-width: 768px) {
  #Data {
    width: 96%;
    margin: 16px auto;
  }

  #title {
    font-size: 22px;
  }
}
</style>
