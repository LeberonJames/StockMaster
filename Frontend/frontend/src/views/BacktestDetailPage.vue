<template>
  <div class="detail-page">
    <el-card shadow="never" class="summary-card">
      <template #header>
        <div class="page-header">
          <span>回测详情</span>
          <el-button @click="goBack">返回</el-button>
        </div>
      </template>

      <div class="summary-grid" v-if="summary">
        <div class="summary-item">
          <div class="label">策略收益</div>
          <div class="value">{{ summary.sy }}</div>
        </div>
        <div class="summary-item">
          <div class="label">年化收益</div>
          <div class="value">{{ summary.nsy }}</div>
        </div>
        <div class="summary-item">
          <div class="label">最大回撤</div>
          <div class="value">{{ summary.hc }}</div>
        </div>
        <div class="summary-item">
          <div class="label">夏普比率</div>
          <div class="value">{{ summary.xp }}</div>
        </div>
      </div>
    </el-card>

    <el-row :gutter="16">
      <el-col :span="24">
        <el-card shadow="never">
          <template #header>资产曲线</template>
          <div ref="equityChartRef" class="chart-box"></div>
        </el-card>
      </el-col>

      <el-col :span="24" style="margin-top: 16px">
        <el-card shadow="never">
          <template #header>买卖点分布</template>
          <div ref="tradeChartRef" class="chart-box"></div>
        </el-card>
      </el-col>

      <el-col :span="12" style="margin-top: 16px">
        <el-card shadow="never">
          <template #header>收益分布</template>
          <div ref="profitChartRef" class="chart-box small-chart"></div>
        </el-card>
      </el-col>

      <el-col :span="12" style="margin-top: 16px">
        <el-card shadow="never">
          <template #header>持仓时间分布</template>
          <div ref="holdingChartRef" class="chart-box small-chart"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as echarts from 'echarts'
import request from '../utils/request'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()

const backtestId = route.params.backtestId
const summary = ref(null)
const detailData = ref(null)

const equityChartRef = ref(null)
const tradeChartRef = ref(null)
const profitChartRef = ref(null)
const holdingChartRef = ref(null)

let equityChart = null
let tradeChart = null
let profitChart = null
let holdingChart = null

const goBack = () => {
  router.back()
}

const initCharts = () => {
  if (equityChartRef.value) equityChart = echarts.init(equityChartRef.value)
  if (tradeChartRef.value) tradeChart = echarts.init(tradeChartRef.value)
  if (profitChartRef.value) profitChart = echarts.init(profitChartRef.value)
  if (holdingChartRef.value) holdingChart = echarts.init(holdingChartRef.value)
}

const normalizeTime = (time) => {
  if (!time) return null
  return new Date(String(time).replace('T', ' ').substring(0, 19)).getTime()
}

const renderCharts = () => {
  if (!detailData.value) return

  const equityCurve = detailData.value.equityCurve || []
  const buyPoints = detailData.value.buyPoints || []
  const sellPoints = detailData.value.sellPoints || []
  const profitDist = detailData.value.profitDist || []
  const holdingDaysDist = detailData.value.holdingDaysDist || []

  const timeList = equityCurve.map(item => item.time)
  const assetList = equityCurve.map(item => item.asset)

  if (equityChart) {
    equityChart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: {
        type: 'category',
        data: timeList,
      },
      yAxis: {
        type: 'value',
      },
      series: [
        {
          name: '资产',
          type: 'line',
          smooth: true,
          data: assetList,
        },
      ],
    })
  }

  if (tradeChart) {
  const buySeries = buyPoints
    .map(item => ({
      value: [normalizeTime(item.time), Number(item.price || 0)],
      code: item.code || '',
    }))
    .filter(item => item.value[0] && item.value[1] > 0)

  const sellSeries = sellPoints
    .map(item => ({
      value: [normalizeTime(item.time), Number(item.price || 0)],
      code: item.code || '',
    }))
    .filter(item => item.value[0] && item.value[1] > 0)

  tradeChart.setOption({
    tooltip: {
      trigger: 'item',
      formatter: (params) => {
        const data = params.data || {}
        const time = data.value ? new Date(data.value[0]).toLocaleDateString() : ''
        const price = data.value ? data.value[1] : ''
        return `${params.seriesName}<br/>时间：${time}<br/>价格：${price}<br/>代码：${data.code || ''}`
      },
    },
    legend: {
      data: ['买点', '卖点'],
    },
    xAxis: {
      type: 'time',
    },
    yAxis: {
      type: 'value',
      name: '价格',
      scale: true,
    },
    series: [
      {
        name: '买点',
        type: 'scatter',
        data: buySeries,
        symbolSize: 10,
        itemStyle: {
          color: '#5470c6',
        },
      },
      {
        name: '卖点',
        type: 'scatter',
        data: sellSeries,
        symbolSize: 10,
        itemStyle: {
          color: '#91cc75',
        },
      },
    ],
  })
}

  if (profitChart) {
    profitChart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: {
        type: 'category',
        data: profitDist.map((_, index) => `第${index + 1}笔`),
      },
      yAxis: {
        type: 'value',
      },
      series: [
        {
          name: '单笔收益',
          type: 'bar',
          data: profitDist,
        },
      ],
    })
  }

  if (holdingChart) {
    holdingChart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: {
        type: 'category',
        data: holdingDaysDist.map((_, index) => `第${index + 1}笔`),
      },
      yAxis: {
        type: 'value',
      },
      series: [
        {
          name: '持仓天数',
          type: 'bar',
          data: holdingDaysDist,
        },
      ],
    })
  }
}

const fetchDetail = async () => {
  try {
    const response = await request.get(`/api/backtest/${backtestId}/detail`)
    const res = response.data

    if (res.code === 200 && res.success) {
       detailData.value = res.data
        summary.value = res.data.summary || {}

        console.log('detail =', res.data)
        console.log('buyPoints count =', res.data.buyPoints?.length || 0)
        console.log('sellPoints count =', res.data.sellPoints?.length || 0)

        await nextTick()
        initCharts()
        renderCharts()
    } else {
      ElMessage.error(res.message || '获取回测详情失败')
    }
  } catch (error) {
    console.error('获取回测详情失败:', error)
    ElMessage.error('获取回测详情失败')
  }
}

const resizeCharts = () => {
  equityChart?.resize()
  tradeChart?.resize()
  profitChart?.resize()
  holdingChart?.resize()
}

onMounted(() => {
  fetchDetail()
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
.detail-page {
  padding: 16px;
}

.summary-card {
  margin-bottom: 16px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.summary-item {
  background: #f6f8fa;
  border-radius: 8px;
  padding: 16px;
  text-align: center;
}

.label {
  font-size: 14px;
  color: #666;
  margin-bottom: 8px;
}

.value {
  font-size: 20px;
  font-weight: 600;
  color: #222;
}

.chart-box {
  width: 100%;
  height: 420px;
}

.small-chart {
  height: 320px;
}
</style>
