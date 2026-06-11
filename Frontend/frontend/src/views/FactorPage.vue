<template>
  <div>
    <Manage />

    <div id="Factor">
      <el-card class="box-card">
        <template #header>
          <div class="card-header">
            <div>
              <p class="title">因子看板</p>
              <p class="subtitle">因子筛选、分位收益、IC 与 IR 分析</p>
            </div>
            <el-button type="primary" :loading="loading" @click="queryFactor">
              查询分析
            </el-button>
          </div>
        </template>

        <el-form label-width="110px" class="filter-form">
          <el-form-item label="分类">
            <el-checkbox-group v-model="form.factor_categories" @change="queryFactor">
              <el-checkbox label="基础科目及衍生类因子" />
              <el-checkbox label="情绪类因子" />
              <el-checkbox label="动量类因子" />
              <el-checkbox label="质量类因子" />
              <el-checkbox label="成长类因子" />
              <el-checkbox label="风险类因子" />
              <el-checkbox label="技术指标因子" />
            </el-checkbox-group>
          </el-form-item>

          <el-form-item label="股票池">
            <el-radio-group v-model="form.stock_pool" @change="queryFactor">
              <el-radio label="000300.XSHG">沪深300</el-radio>
              <el-radio label="000905.XSHG">中证500</el-radio>
              <el-radio label="000906.XSHG">中证800</el-radio>
              <el-radio label="000852.XSHG">中证1000</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="回测周期">
            <el-radio-group v-model="form.period" @change="queryFactor">
              <el-radio label="3M">近3个月</el-radio>
              <el-radio label="1Y">近1年</el-radio>
              <el-radio label="3Y">近3年</el-radio>
              <el-radio label="10Y">近10年</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="组合构建">
            <el-radio-group v-model="form.portfolio_type" @change="queryFactor">
              <el-radio label="LONG_ONLY">纯多头组合</el-radio>
              <el-radio label="LONG_SHORT_1">多空组合 I</el-radio>
              <el-radio label="LONG_SHORT_2">多空组合 II</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="手续费滑点">
            <el-radio-group v-model="form.fee_type" @change="queryFactor">
              <el-radio label="NONE">无</el-radio>
              <el-radio label="LOW">3‰佣金 + 1‰印花税</el-radio>
              <el-radio label="FULL">3‰佣金 + 1‰印花税 + 1%滑点</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="过滤选项">
            <el-checkbox v-model="form.filter_paused" @change="queryFactor">过滤停牌股</el-checkbox>
            <el-checkbox v-model="form.filter_limit" @change="queryFactor">过滤涨停股</el-checkbox>
          </el-form-item>
        </el-form>
      </el-card>

      <el-card class="box-card result-card">
        <template #header>
          <span class="section-title">因子表现结果</span>
        </template>

        <el-table :data="tableData" border stripe style="width: 100%">
          <el-table-column prop="factor_name" label="因子名称" min-width="200" />

          <el-table-column
            prop="min_quantile_excess_return"
            label="最小分位数组超额年化收益率"
            min-width="210"
          >
            <template #default="{ row }">
              <span :class="row.min_quantile_excess_return >= 0 ? 'red' : 'green'">
                {{ row.min_quantile_excess_return }}%
              </span>
            </template>
          </el-table-column>

          <el-table-column
            prop="max_quantile_excess_return"
            label="最大分位数组超额年化收益率"
            min-width="210"
          >
            <template #default="{ row }">
              <span :class="row.max_quantile_excess_return >= 0 ? 'red' : 'green'">
                {{ row.max_quantile_excess_return }}%
              </span>
            </template>
          </el-table-column>

          <el-table-column
            prop="min_quantile_turnover"
            label="最小分位数组换手率"
            min-width="170"
          >
            <template #default="{ row }">
              {{ row.min_quantile_turnover }}%
            </template>
          </el-table-column>

          <el-table-column
            prop="max_quantile_turnover"
            label="最大分位数组换手率"
            min-width="170"
          >
            <template #default="{ row }">
              {{ row.max_quantile_turnover }}%
            </template>
          </el-table-column>

          <el-table-column prop="ic_mean" label="IC均值" min-width="100" />
          <el-table-column prop="ir" label="IR值" min-width="100" />
        </el-table>
      </el-card>

      <el-card class="box-card chart-card">
        <template #header>
          <span class="section-title">分位数组合收益曲线</span>
        </template>
        <div ref="quantileChartRef" class="chart"></div>
      </el-card>

      <el-card class="box-card chart-card">
        <template #header>
          <span class="section-title">IC 时间序列</span>
        </template>
        <div ref="icChartRef" class="chart"></div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import request from '../utils/request'
import Manage from '../components/ManagePage.vue'

const loading = ref(false)
const tableData = ref([])

const quantileChartRef = ref(null)
const icChartRef = ref(null)

let quantileChart = null
let icChart = null

const form = reactive({
  factor_categories: [
    '基础科目及衍生类因子',
    '情绪类因子',
    '动量类因子',
    '质量类因子',
    '成长类因子',
    '风险类因子',
    '技术指标因子',
  ],
  stock_pool: '000905.XSHG',
  period: '3Y',
  portfolio_type: 'LONG_ONLY',
  fee_type: 'NONE',
  filter_paused: true,
  filter_limit: true,
})

const queryFactor = async () => {
  loading.value = true

  try {
    const response = await request.post('/api/factor/analyze', {
      factor_categories: form.factor_categories,
      stock_pool: form.stock_pool,
      period: form.period,
      portfolio_type: form.portfolio_type,
      fee_type: form.fee_type,
      filter_paused: form.filter_paused,
      filter_limit: form.filter_limit,
    })

    const res = response.data

    if (res.code === 200 && res.success) {
      const data = res.data || {}

      tableData.value = data.table || []

      await nextTick()

      renderQuantileChart(data.charts?.quantile_return_curve || [])
      renderIcChart(data.charts?.ic_series || [])

      ElMessage.success('因子分析完成')
    } else {
      ElMessage.error(res.message || '因子分析失败')
    }
  } catch (error) {
    console.error('因子分析失败:', error)
    ElMessage.error('因子分析失败，请检查后端')
  } finally {
    loading.value = false
  }
}

const renderQuantileChart = (rows) => {
  if (!quantileChartRef.value) return

  if (!quantileChart) {
    quantileChart = echarts.init(quantileChartRef.value)
  }

  quantileChart.setOption({
    tooltip: {
      trigger: 'axis',
    },
    legend: {
      data: ['Q1', 'Q5', 'Q10', 'LongShort'],
    },
    grid: {
      left: 50,
      right: 30,
      top: 50,
      bottom: 40,
    },
    xAxis: {
      type: 'category',
      data: rows.map((item) => item.date),
    },
    yAxis: {
      type: 'value',
    },
    series: [
      {
        name: 'Q1',
        type: 'line',
        smooth: true,
        data: rows.map((item) => item.Q1),
      },
      {
        name: 'Q5',
        type: 'line',
        smooth: true,
        data: rows.map((item) => item.Q5),
      },
      {
        name: 'Q10',
        type: 'line',
        smooth: true,
        data: rows.map((item) => item.Q10),
      },
      {
        name: 'LongShort',
        type: 'line',
        smooth: true,
        data: rows.map((item) => item.LongShort),
      },
    ],
  })
}

const renderIcChart = (rows) => {
  if (!icChartRef.value) return

  if (!icChart) {
    icChart = echarts.init(icChartRef.value)
  }

  icChart.setOption({
    tooltip: {
      trigger: 'axis',
    },
    legend: {
      data: ['IC'],
    },
    grid: {
      left: 50,
      right: 30,
      top: 50,
      bottom: 40,
    },
    xAxis: {
      type: 'category',
      data: rows.map((item) => item.date),
    },
    yAxis: {
      type: 'value',
    },
    series: [
      {
        name: 'IC',
        type: 'line',
        smooth: true,
        data: rows.map((item) => item.ic),
      },
    ],
  })
}

const resizeCharts = () => {
  if (quantileChart) {
    quantileChart.resize()
  }

  if (icChart) {
    icChart.resize()
  }
}

onMounted(() => {
  queryFactor()
  window.addEventListener('resize', resizeCharts)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)

  if (quantileChart) {
    quantileChart.dispose()
    quantileChart = null
  }

  if (icChart) {
    icChart.dispose()
    icChart = null
  }
})
</script>

<style scoped>
#Factor {
  width: 94%;
  max-width: 1400px;
  display: block;
  margin: 30px auto;
  text-align: left;
}

.box-card {
  margin-bottom: 18px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.title {
  font-size: 28px;
  font-weight: 500;
  margin: 0;
}

.subtitle {
  margin-top: 6px;
  color: #909399;
  font-size: 14px;
}

.section-title {
  font-size: 18px;
  font-weight: 600;
}

.filter-form {
  margin-top: 10px;
}

.chart {
  width: 100%;
  height: 360px;
}

.red {
  color: #f56c6c;
}

.green {
  color: #67c23a;
}

@media screen and (max-width: 768px) {
  #Factor {
    width: 96%;
    margin: 16px auto;
  }

  .title {
    font-size: 22px;
  }
}
</style>
