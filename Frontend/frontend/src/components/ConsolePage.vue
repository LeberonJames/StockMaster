<template>
  <div class="console-page">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>回测控制台</span>

          <div class="header-actions">
            <el-select
              v-model="selectedDataId"
              placeholder="请选择数据集"
              style="width: 220px"
              clearable
            >
              <el-option
                v-for="item in dataOptions"
                :key="item.data_id"
                :label="`${item.data_name}（${formatDataType(item.data_type)}）`"
                :value="item.data_id"
              />
            </el-select>

            <el-button type="primary" :loading="running" @click="runBacktest">
              运行回测
            </el-button>

            <el-button @click="getHistoryData">
              刷新历史
            </el-button>
          </div>
        </div>
      </template>

      <el-alert
        v-if="!strategyId"
        title="请先创建或选择策略后再运行回测"
        type="warning"
        show-icon
        :closable="false"
        class="mb-16"
      />

      <el-alert
        v-if="dataOptions.length === 0"
        title="当前暂无可用数据集，请先到数据管理页面上传 CSV 数据"
        type="info"
        show-icon
        :closable="false"
        class="mb-16"
      />

      <div v-if="running || progress > 0" class="progress-area">
        <el-progress :percentage="progress" :stroke-width="18" striped striped-flow />
        <p class="progress-text">{{ progressMessage }}</p>
      </div>

      <el-tabs v-model="activeMonitorTab" class="monitor-tabs">
  <el-tab-pane label="日志" name="log">
    <div class="monitor-box">
      <div v-if="logList.length === 0" class="monitor-empty">暂无日志</div>
      <div v-for="(item, index) in logList" :key="`log-${index}`" class="monitor-line">
        {{ item }}
      </div>
    </div>
  </el-tab-pane>

  <el-tab-pane label="错误" name="error">
    <div class="monitor-box error-box">
      <div v-if="errorList.length === 0" class="monitor-empty">暂无错误</div>
      <div
        v-for="(item, index) in errorList"
        :key="`error-${index}`"
        class="monitor-line error-line"
      >
        {{ item }}
      </div>
    </div>
  </el-tab-pane>
</el-tabs>

      <el-divider />

      <el-table :data="historyData" border style="width: 100%">
        <el-table-column prop="time" label="回测时间" min-width="170" />
        <el-table-column prop="sy" label="策略收益" min-width="100" />
        <el-table-column prop="nsy" label="年化收益" min-width="100" />
        <el-table-column prop="hc" label="最大回撤" min-width="100" />
        <el-table-column prop="xp" label="夏普比率" min-width="100" />

        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button
              :disabled="!row.backtest_id || !row.report_path"
              type="primary"
              size="small"
              @click="downloadReport(row)"
            >
              下载报告
            </el-button>

            <el-button
              :disabled="!row.backtest_id"
              type="success"
              size="small"
              @click="goDetail(row)"
            >
              回测详情
            </el-button>

            <el-button
              :disabled="!row.backtest_id"
              type="danger"
              size="small"
              @click="deleteThis(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { ref, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import fileDownload from 'js-file-download'
import request from '../utils/request'

const props = defineProps({
  props_strategy_id: {
    type: [Number, String],
    default: 0,
  },
  value: {
    type: String,
    default: '',
  },
})

const historyData = ref([])
const dataOptions = ref([])
const selectedDataId = ref(null)

const running = ref(false)
const progress = ref(0)
const progressMessage = ref('等待提交回测任务')

const strategyId = ref(Number(props.props_strategy_id || 0))
const websocket = ref(null)
let websocketReadyPromise = null
const activeMonitorTab = ref('log')
const logList = ref([])
const errorList = ref([])
const router = useRouter()

const getUserId = () => {
  return sessionStorage.getItem('user_id')
}

const appendLog = async (text) => {
  logList.value.push(text)
  await nextTick()
}

const appendError = async (text) => {
  errorList.value.push(text)
  activeMonitorTab.value = 'error'
  await nextTick()
}

const clearMonitor = () => {
  logList.value = []
  errorList.value = []
  activeMonitorTab.value = 'log'
}

const getNowTime = () => {
  const now = new Date()
  const year = now.getFullYear()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  const hour = String(now.getHours()).padStart(2, '0')
  const minute = String(now.getMinutes()).padStart(2, '0')
  const second = String(now.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${minute}:${second}`
}

const formatDataType = (type) => {
  if (type === 0 || type === '0') return '公开数据'
  return '私有数据'
}

const connectWebSocket = () => {
  const userId = getUserId()

  if (!userId) {
    return Promise.resolve(false)
  }

  if (websocket.value && websocket.value.readyState === WebSocket.OPEN) {
    return Promise.resolve(true)
  }

  if (
    websocket.value &&
    websocket.value.readyState === WebSocket.CONNECTING &&
    websocketReadyPromise
  ) {
    return websocketReadyPromise
  }

  const wsUrl = `ws://localhost:8080/ws/backtest?user_id=${userId}`

  websocket.value = new WebSocket(wsUrl)
  const socket = websocket.value

  websocketReadyPromise = new Promise((resolve) => {
    let settled = false

    const settle = (ready) => {
      if (settled) {
        return
      }

      settled = true
      websocketReadyPromise = null
      resolve(ready)
    }

    socket.onopen = () => {
      console.log('WebSocket 已连接')
      settle(true)
    }

    socket.onmessage = async (event) => {
      try {
        const data = JSON.parse(event.data)

        console.log('WebSocket 消息：', data)

        const type = data.type || 'progress'
        const message = data.message || ''

        // 兼容后端可能发送 strategy_id 或 strategyId
        const messageStrategyId = data.strategy_id ?? data.strategyId

        // 如果消息里带了策略编号，就校验；如果没带，就不要拦截
        if (
          messageStrategyId !== undefined &&
          messageStrategyId !== null &&
          Number(messageStrategyId) !== Number(strategyId.value)
        ) {
          return
        }

        // 统一失败处理函数
        const handleFail = async (msg) => {
          running.value = false
          progress.value = 0
          progressMessage.value = '回测失败'

          await appendError(msg)
          await appendLog(`[错误] ${msg}`)

          ElMessage.error(msg)
        }

        if (type === 'progress') {
          // 如果后端用 progress 发送失败，也要停止
          if (message.includes('失败') || message.includes('错误')) {
            await handleFail(message || '回测失败')
            return
          }

          progress.value = Number(data.progress || 0)
          progressMessage.value = message || '正在处理回测任务'
          await appendLog(`[进度] ${message || '正在处理回测任务'}`)

          if (progress.value >= 100) {
            running.value = false
            await getHistoryData()

            setTimeout(() => {
              progress.value = 0
              progressMessage.value = '等待提交回测任务'
            }, 1500)
          }

          return
        }

        if (type === 'log') {
          await appendLog(message)

          // 关键：有些错误是作为 Python 日志发来的，不是 error 类型
          if (
            message.includes('SyntaxError') ||
            message.includes('IndentationError') ||
            message.includes('TabError') ||
            message.includes('ModuleNotFoundError') ||
            message.includes('Timeout') ||
            message.includes('超时')
          ) {
            await handleFail('策略代码存在语法问题或运行失败，请检查代码后重新运行。')
          }

          return
        }

        if (type === 'error') {
          await handleFail(message || '回测失败')
          return
        }
      } catch (error) {
        console.error('解析 WebSocket 消息失败:', error)
      }
    }

    socket.onerror = async (error) => {
      console.error('WebSocket 错误:', error)
      await appendError('WebSocket 连接异常')
      settle(false)
    }

    socket.onclose = () => {
      console.log('WebSocket 已关闭')
      if (websocket.value === socket) {
        websocket.value = null
      }
      settle(false)
    }
  })

  return websocketReadyPromise
}

const closeWebSocket = () => {
  if (websocket.value) {
    websocket.value.close()
    websocket.value = null
  }
}

const getDataOptions = async () => {
  const userId = getUserId()

  if (!userId) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    const response = await request.get('/api/data', {
      params: {
        user_id: userId,
      },
    })

    const res = response.data

    console.log('数据集列表返回：', res)

    if (res.code === 200 && res.success) {
      dataOptions.value = res.data?.datas || []

      if (dataOptions.value.length > 0 && !selectedDataId.value) {
        selectedDataId.value = dataOptions.value[0].data_id
      }
    } else {
      ElMessage.error(res.message || '获取数据集失败')
    }
  } catch (error) {
    console.error('获取数据集失败:', error)
    ElMessage.error('获取数据集失败')
  }
}

const getHistoryData = async () => {
  if (!strategyId.value) {
    historyData.value = []
    return
  }

  try {
    const response = await request.get('/api/backtest/history', {
      params: {
        strategy_id: strategyId.value,
      },
    })

    const res = response.data

    console.log('回测历史返回：', res)

    if (res.code === 200 && res.success) {
      historyData.value = res.data?.backtests || []
    } else {
      ElMessage.error(res.message || '获取回测历史失败')
    }
  } catch (error) {
    console.error('获取回测历史失败:', error)
    ElMessage.error('获取回测历史失败，请稍后重试')
  }
}

const runBacktest = async () => {
  if (!strategyId.value) {
    ElMessage.warning('请先创建或选择策略')
    return
  }

  const userId = getUserId()

  if (!userId) {
    ElMessage.warning('请先登录')
    return
  }

  if (!selectedDataId.value) {
    ElMessage.warning('请选择数据集')
    return
  }

  clearMonitor()

  try {
    running.value = true
    progress.value = 3
    progressMessage.value = '正在连接回测通道'
    await appendLog('[系统] 正在连接回测通道')

    const wsReady = await connectWebSocket()
    if (!wsReady) {
      throw new Error('WebSocket 连接失败，请稍后重试')
    }

    progress.value = 5
    progressMessage.value = '正在提交回测任务'
    await appendLog('[系统] 正在提交回测任务')

    const params = {
      user_id: userId,
      strategy_id: strategyId.value,
      data_id: selectedDataId.value,
      code: props.value,
      time: getNowTime(),
    }

    const response = await request.post('/api/backtest', params)
    const res = response.data

    console.log('提交回测返回：', res)

    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '回测任务已提交')
      await appendLog(`[系统] ${res.message || '回测任务已提交'}`)
    } else {
      running.value = false
      progress.value = 0
      progressMessage.value = '等待提交回测任务'
      await appendError(res.message || '回测提交失败')
      ElMessage.error(res.message || '回测提交失败')
    }
  } catch (error) {
    running.value = false
    progress.value = 0
    progressMessage.value = '等待提交回测任务'
    console.error('回测提交失败:', error)
    await appendError(error?.message || '回测失败，请稍后重试')
    ElMessage.error(error?.message || '回测失败，请稍后重试')
  }
}

const goDetail = (row) => {
  if (!row?.backtest_id) {
    ElMessage.warning('回测编号不存在')
    return
  }

  router.push(`/backtest-detail/${row.backtest_id}`)
}

const downloadReport = async (row) => {
  if (!row.backtest_id) {
    ElMessage.warning('回测编号不存在')
    return
  }

  if (!row.report_path) {
    ElMessage.warning('该记录暂无报告文件')
    return
  }

  try {
    const response = await request.get(`/api/backtest/${row.backtest_id}/report`, {
      responseType: 'arraybuffer',
    })

    const fileName = `回测报告_${formatNumberTime(row.time)}.docx`

    fileDownload(response.data, fileName)

    ElMessage.success('下载成功')
  } catch (error) {
    console.error('下载报告失败:', error)
    ElMessage.error('下载失败，请稍后重试')
  }
}

const deleteThis = async (row) => {
  if (!row.backtest_id) {
    ElMessage.warning('回测编号不存在')
    return
  }

  try {
    await ElMessageBox.confirm('确定删除该回测记录吗？', '确认删除', {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
      type: 'warning',
    })

    const response = await request.delete(`/api/backtest/${row.backtest_id}`)
    const res = response.data

    console.log('删除回测记录返回：', res)

    if (res.code === 200 && res.success) {
      ElMessage.success('删除成功')
      historyData.value = historyData.value.filter(
        (item) => item.backtest_id !== row.backtest_id,
      )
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

const formatNumberTime = (rawTime) => {
  if (!rawTime) return Date.now().toString()

  return rawTime
    .replaceAll('-', '')
    .replaceAll(':', '')
    .replaceAll(' ', '')
}

watch(
  () => props.props_strategy_id,
  async (val) => {
    strategyId.value = Number(val || 0)
    await getHistoryData()
  },
  { immediate: true },
)

onMounted(async () => {
  connectWebSocket()
  await getDataOptions()
  await getHistoryData()
})

onBeforeUnmount(() => {
  closeWebSocket()
})
</script>

<style scoped>
.console-page {
  width: 100%;
  margin: 0 0 20px 0;
  text-align: left;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.header-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  align-items: center;
}

.mb-16 {
  margin-bottom: 16px;
}

.progress-area {
  margin-bottom: 18px;
}

.progress-text {
  margin-top: 8px;
  color: #909399;
  font-size: 13px;
}

.monitor-tabs {
  margin-bottom: 16px;
}

.monitor-box {
  background: #0b0b0b;
  color: #d7f9d1;
  min-height: 220px;
  max-height: 260px;
  overflow-y: auto;
  padding: 12px;
  border-radius: 4px;
  font-family: Consolas, Monaco, monospace;
  font-size: 13px;
}

.monitor-line {
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}

.error-box {
  color: #ffb3b3;
}

.error-line {
  color: #ff6b6b;
}

.monitor-empty {
  color: #999;
}
</style>
