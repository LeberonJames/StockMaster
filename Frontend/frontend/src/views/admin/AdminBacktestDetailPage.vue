<template>
  <div class="admin-page">
    <div class="page-title-row">
      <div>
        <h2>回测详情 #{{ backtestId }}</h2>
        <p>任务记录与报告解析</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Back" @click="router.back()">返回</el-button>
        <el-button :icon="Download" type="primary" :disabled="!record.reportExists" @click="downloadReport">
          下载报告
        </el-button>
      </div>
    </div>

    <section class="detail-section">
      <el-descriptions :column="4" border>
        <el-descriptions-item label="回测ID">{{ record.backtestId }}</el-descriptions-item>
        <el-descriptions-item label="策略ID">{{ record.strategyId }}</el-descriptions-item>
        <el-descriptions-item label="数据ID">{{ record.dataId }}</el-descriptions-item>
        <el-descriptions-item label="时间">{{ record.time }}</el-descriptions-item>
        <el-descriptions-item label="策略收益">{{ record.sy }}</el-descriptions-item>
        <el-descriptions-item label="年化收益">{{ record.nsy }}</el-descriptions-item>
        <el-descriptions-item label="最大回撤">{{ record.hc }}</el-descriptions-item>
        <el-descriptions-item label="夏普比率">{{ record.xp }}</el-descriptions-item>
        <el-descriptions-item label="报告状态">
          <el-tag :type="record.reportExists ? 'success' : 'danger'">
            {{ record.reportStatusText || '未知' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="报告路径" :span="3">
          <span class="path-text">{{ record.reportPath || '-' }}</span>
        </el-descriptions-item>
      </el-descriptions>
    </section>

    <section class="detail-section">
      <div class="section-title">报告图表</div>
      <el-alert v-if="parseMessage" :closable="false" type="info" show-icon :title="parseMessage" />
      <div v-else class="chart-grid">
        <div ref="equityChartRef" class="chart-box"></div>
        <div ref="tradeChartRef" class="chart-box"></div>
        <div ref="profitChartRef" class="chart-box small-chart"></div>
        <div ref="holdingChartRef" class="chart-box small-chart"></div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Back, Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import fileDownload from 'js-file-download'
import request from '../../utils/request'
import { getAdminUserId } from '../../utils/admin'

const route = useRoute()
const router = useRouter()
const backtestId = route.params.backtestId

const record = ref({})
const parseMessage = ref('')
const detailData = ref(null)
const equityChartRef = ref(null)
const tradeChartRef = ref(null)
const profitChartRef = ref(null)
const holdingChartRef = ref(null)

let equityChart = null
let tradeChart = null
let profitChart = null
let holdingChart = null

const loadRecord = async () => {
  const response = await request.get(`/api/admin/backtests/${backtestId}`, {
    params: {
      admin_user_id: getAdminUserId(),
    },
  })
  const res = response.data
  if (res.code === 200 && res.success) {
    record.value = res.data?.backtest || {}
  } else {
    ElMessage.error(res.message || '获取回测详情失败')
  }
}

const loadParsedDetail = async () => {
  try {
    const response = await request.get(`/api/backtest/${backtestId}/detail`)
    const res = response.data
    if (res.code === 200 && res.success) {
      detailData.value = res.data || {}
      parseMessage.value = ''
      await nextTick()
      initCharts()
      renderCharts()
    } else {
      parseMessage.value = res.message || '报告详情无法解析'
    }
  } catch (error) {
    console.error('解析回测报告失败:', error)
    parseMessage.value = '报告详情无法解析'
  }
}

const initCharts = () => {
  if (equityChartRef.value && !equityChart) equityChart = echarts.init(equityChartRef.value)
  if (tradeChartRef.value && !tradeChart) tradeChart = echarts.init(tradeChartRef.value)
  if (profitChartRef.value && !profitChart) profitChart = echarts.init(profitChartRef.value)
  if (holdingChartRef.value && !holdingChart) holdingChart = echarts.init(holdingChartRef.value)
}

const normalizeTime = (time) => {
  if (!time) return null
  return new Date(String(time).replace('T', ' ').substring(0, 19)).getTime()
}

const renderCharts = () => {
  const equityCurve = detailData.value?.equityCurve || []
  const buyPoints = detailData.value?.buyPoints || []
  const sellPoints = detailData.value?.sellPoints || []
  const profitDist = detailData.value?.profitDist || []
  const holdingDaysDist = detailData.value?.holdingDaysDist || []

  equityChart?.setOption({
    title: { text: '资产曲线', left: 12, top: 8, textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: equityCurve.map((item) => item.time) },
    yAxis: { type: 'value' },
    grid: { left: 48, right: 20, top: 48, bottom: 36 },
    series: [{ name: '资产', type: 'line', smooth: true, data: equityCurve.map((item) => item.asset) }],
  })

  const buySeries = buyPoints
    .map((item) => ({
      value: [normalizeTime(item.time), Number(item.price || 0)],
      code: item.code || '',
    }))
    .filter((item) => item.value[0] && item.value[1] > 0)

  const sellSeries = sellPoints
    .map((item) => ({
      value: [normalizeTime(item.time), Number(item.price || 0)],
      code: item.code || '',
    }))
    .filter((item) => item.value[0] && item.value[1] > 0)

  tradeChart?.setOption({
    title: { text: '买卖点分布', left: 12, top: 8, textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'item' },
    legend: { top: 28, data: ['买点', '卖点'] },
    xAxis: { type: 'time' },
    yAxis: { type: 'value', name: '价格', scale: true },
    grid: { left: 48, right: 20, top: 68, bottom: 36 },
    series: [
      { name: '买点', type: 'scatter', data: buySeries, symbolSize: 10 },
      { name: '卖点', type: 'scatter', data: sellSeries, symbolSize: 10 },
    ],
  })

  profitChart?.setOption({
    title: { text: '收益分布', left: 12, top: 8, textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: profitDist.map((_, index) => `第${index + 1}笔`) },
    yAxis: { type: 'value' },
    grid: { left: 48, right: 20, top: 48, bottom: 36 },
    series: [{ name: '单笔收益', type: 'bar', data: profitDist }],
  })

  holdingChart?.setOption({
    title: { text: '持仓时间分布', left: 12, top: 8, textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: holdingDaysDist.map((_, index) => `第${index + 1}笔`) },
    yAxis: { type: 'value' },
    grid: { left: 48, right: 20, top: 48, bottom: 36 },
    series: [{ name: '持仓天数', type: 'bar', data: holdingDaysDist }],
  })
}

const downloadReport = async () => {
  try {
    const response = await request.get(`/api/backtest/${backtestId}/report`, {
      responseType: 'arraybuffer',
    })
    fileDownload(response.data, `回测报告_${backtestId}.docx`)
    ElMessage.success('下载成功')
  } catch (error) {
    console.error('下载报告失败:', error)
    ElMessage.error('下载报告失败')
  }
}

const resizeCharts = () => {
  equityChart?.resize()
  tradeChart?.resize()
  profitChart?.resize()
  holdingChart?.resize()
}

onMounted(async () => {
  await loadRecord()
  await loadParsedDetail()
  window.addEventListener('resize', resizeCharts)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  equityChart?.dispose()
  tradeChart?.dispose()
  profitChart?.dispose()
  holdingChart?.dispose()
})
</script>

<style scoped>
.page-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.header-actions {
  display: flex;
  gap: 10px;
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

.detail-section {
  background: #ffffff;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 16px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 12px;
}

.path-text {
  word-break: break-all;
}

.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(260px, 1fr));
  gap: 16px;
}

.chart-box {
  height: 360px;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
}

.small-chart {
  height: 300px;
}

@media screen and (max-width: 900px) {
  .chart-grid {
    grid-template-columns: 1fr;
  }
}
</style>
