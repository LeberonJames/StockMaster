<template>
  <div class="forum-create-page">
    <el-card shadow="never">
      <template #header>
        <div class="page-header">
          <span>发布帖子</span>
          <el-button @click="goBack">返回</el-button>
        </div>
      </template>

      <el-form label-width="110px" class="create-form">
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="请输入帖子标题" />
        </el-form-item>

        <el-form-item label="正文">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="6"
            placeholder="请输入帖子正文内容"
          />
        </el-form-item>

        <el-form-item label="策略ID">
          <div class="row-inline">
            <el-input
              v-model="form.strategyId"
              placeholder="请输入策略ID"
              clearable
              style="width: 260px"
            />
            <el-button @click="loadBacktestHistory">查询回测记录</el-button>
          </div>
        </el-form-item>

        <el-form-item label="选择回测记录">
          <el-select
            v-model="form.backtestId"
            placeholder="请选择一条已有回测记录"
            style="width: 100%"
            clearable
            @change="handleBacktestChange"
          >
            <el-option
              v-for="item in backtestOptions"
              :key="item.backtest_id"
              :label="buildBacktestLabel(item)"
              :value="item.backtest_id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="回测摘要" v-if="selectedBacktest">
          <div class="summary-box">
            <div>回测时间：{{ selectedBacktest.time }}</div>
            <div>策略收益：{{ selectedBacktest.sy }}</div>
            <div>年化收益：{{ selectedBacktest.nsy }}</div>
            <div>最大回撤：{{ selectedBacktest.hc }}</div>
            <div>夏普比率：{{ selectedBacktest.xp }}</div>
            <div>报告路径：{{ selectedBacktest.report_path || '无' }}</div>
          </div>
        </el-form-item>

        <el-form-item label="策略代码">
          <el-input
            v-model="form.code"
            type="textarea"
            :rows="14"
            placeholder="请输入你要分享的策略代码"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="submitPost">
            发布
          </el-button>
          <el-button @click="resetForm">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '../utils/request'

const router = useRouter()
const submitting = ref(false)

const form = reactive({
  title: '',
  content: '',
  strategyId: '',
  backtestId: '',
  code: '',
})

const backtestOptions = ref([])
const selectedBacktest = ref(null)

const goBack = () => {
  router.back()
}

const resetForm = () => {
  form.title = ''
  form.content = ''
  form.strategyId = ''
  form.backtestId = ''
  form.code = ''
  backtestOptions.value = []
  selectedBacktest.value = null
}

const buildBacktestLabel = (item) => {
  return `${item.time} | 收益:${item.sy} | 年化:${item.nsy} | 回撤:${item.hc}`
}

const loadBacktestHistory = async () => {
  if (!form.strategyId || String(form.strategyId).trim() === '') {
    ElMessage.warning('请先输入策略ID')
    return
  }

  try {
    const response = await request.get('/api/backtest/history', {
      params: {
        strategy_id: Number(form.strategyId),
      },
    })

    const res = response.data
    if (res.code === 200 && res.success) {
      backtestOptions.value = res.data?.backtests || []

      if (backtestOptions.value.length === 0) {
        selectedBacktest.value = null
        form.backtestId = ''
        ElMessage.warning('该策略暂无回测记录')
        return
      }

      ElMessage.success('回测记录加载成功')
    } else {
      ElMessage.error(res.message || '获取回测记录失败')
    }
  } catch (error) {
    console.error('获取回测记录失败:', error)
    ElMessage.error('获取回测记录失败')
  }
}

const handleBacktestChange = (value) => {
  const target = backtestOptions.value.find(
    (item) => Number(item.backtest_id) === Number(value)
  )
  selectedBacktest.value = target || null
}

const submitPost = async () => {
  const userId = sessionStorage.getItem('user_id') || sessionStorage.getItem('user')

  if (!userId) {
    ElMessage.warning('请先登录')
    return
  }

  if (!form.title || !form.title.trim()) {
    ElMessage.warning('请输入标题')
    return
  }

  if (!form.content || !form.content.trim()) {
    ElMessage.warning('请输入正文')
    return
  }

  if (!form.strategyId || String(form.strategyId).trim() === '') {
    ElMessage.warning('请输入策略ID')
    return
  }

  if (!form.backtestId || String(form.backtestId).trim() === '') {
    ElMessage.warning('请选择回测记录')
    return
  }

  if (!form.code || !form.code.trim()) {
    ElMessage.warning('请输入策略代码')
    return
  }

  const params = {
    userId: userId,
    strategyId: Number(form.strategyId),
    backtestId: Number(form.backtestId),
    title: form.title.trim(),
    content: form.content.trim(),
    code: form.code,
  }

  try {
    submitting.value = true

    const response = await request.post('/api/forum/posts', params)
    const res = response.data

    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '发帖成功')
      const postId = res.data?.postId
      if (postId) {
        router.push(`/forum/${postId}`)
      } else {
        router.push('/forum')
      }
    } else {
      ElMessage.error(res.message || '发帖失败')
    }
  } catch (error) {
    console.error('发帖失败:', error)
    ElMessage.error('发帖失败')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.forum-create-page {
  padding: 16px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.create-form {
  max-width: 950px;
}

.row-inline {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
}

.summary-box {
  width: 100%;
  background: #f6f8fa;
  border-radius: 8px;
  padding: 12px 14px;
  line-height: 1.9;
  color: #333;
  word-break: break-word;
}
</style>
