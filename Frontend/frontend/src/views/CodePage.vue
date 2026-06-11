<template>
  <div>
    <Manage />

    <div class="code-page">
      <div class="page-header">
        <div>
          <p id="title">策略名称：{{ strategyName || '未命名策略' }}</p>
          <p class="subtitle">策略编号：{{ strategyId || '尚未创建' }}</p>
        </div>

        <div class="toolbar">
          <el-button type="primary" @click="saveCode">保存代码</el-button>
          <el-button @click="goBack">返回策略列表</el-button>
        </div>
      </div>

      <el-row :gutter="20" class="code-layout">
        <el-col :xs="24" :sm="24" :md="12" :lg="12" :xl="12">
          <div class="panel">
            <CodeMirror v-model:value="code" @resetCode="onResetToTemplate" />
          </div>
        </el-col>

        <el-col :xs="24" :sm="24" :md="12" :lg="12" :xl="12">
          <div class="panel">
            <Console v-model:value="code" :props_strategy_id="strategyId" />
          </div>
        </el-col>
      </el-row>

      <el-dialog
        v-model="showModal"
        title="请输入策略名称"
        width="500px"
        :close-on-click-modal="false"
        @close="cancel"
      >
        <el-form :model="formItem" label-width="80px">
          <el-form-item label="策略名称">
            <el-input
              v-model="formItem.strategy_name"
              placeholder="请输入策略名称"
              @keyup.enter="ok"
            />
          </el-form-item>
        </el-form>

        <template #footer>
          <el-button @click="cancel">取消</el-button>
          <el-button type="primary" @click="ok">确定</el-button>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '../utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import Manage from '../components/ManagePage.vue'
import CodeMirror from '../components/CodeMirror.vue'
import Console from '../components/ConsolePage.vue'

const route = useRoute()
const router = useRouter()

const code = ref(`# -*- coding: utf-8 -*-
# @Author: youerning
# @Email: 1697232065@qq.com
import sys
# print(sys.path)
# sys.path.append('../')

# 如果后续需要在本地运行，请改成你自己的 Python 项目路径
# 例如：sys.path.append('C:\\\\Users\\\\Dell\\\\your_project_path')

"""
通过蜡烛图吊颈线及RSI超卖买入, 下周一之前卖出

入场点: 吊颈线加RSI < 20
出场点:
    止损: 吊颈线最下方
    止盈: 阻力位或者RSI > 80
    截至时间: 下周一之前
"""
import json
import os
import sys
import talib
from os import path
from datetime import datetime
from nobody.utils import load_hist
from nobody.settings import config
from nobody.utils.utils import load_n_hist
from nobody.utils.utils import read_csv
from nobody.backtest import BackTest
from nobody.reporter import Plotter


class MyBackTest(BackTest):
    def initialize(self):
        self.info("initialize")
        self.loss_threshold = 0.03
        self.porfit_threshold = 0.05

    def on_tick(self, tick):
        # 周四全部清仓
        position = self.ctx.broker.position
        if tick.weekday() == 3:
            for code in list(position.keys()):
                try:
                    self.ctx.broker.sell_all(code)
                except:
                    continue
            return

        if tick.weekday() != 4:
            for code in position:
                pass

        tick_data = self.ctx["tick_data"]
        if tick_data == {}:
            return

        sh_index_atr5 = tick_data["000001.SZ"]["atr5"]
        sh_index_atr10 = tick_data["000001.SZ"]["atr10"]
        if sh_index_atr5 >= sh_index_atr10:
            return

        for code, hist in tick_data.items():
            if hist["ma10"] > 1.03 * hist["ma20"]:
                self.ctx.broker.buy(code, 500)

            if hist["ma10"] < 0.98 * hist["ma20"] and code in self.ctx.broker.position:
                self.ctx.broker.sell(code, 200)


if __name__ == '__main__':
    feed = {}

    sh_index_path = path.join(config["STOCK_DATA_PATH"], "000001.SZ.csv")
    sh_index = read_csv(sh_index_path)
    sh_index["atr5"] = talib.ATR(sh_index.high, sh_index.low, sh_index.close, 5)
    sh_index["atr10"] = talib.ATR(sh_index.high, sh_index.low, sh_index.close, 10)
    sh_index["ma5"] = talib.MA(sh_index.close, 5)
    sh_index["ma10"] = talib.MA(sh_index.close, 10)
    feed['000001.SZ'] = sh_index

    for code, hist in load_n_hist(10).items():
        hist["ma10"] = talib.MA(hist.close, 10)
        hist["ma20"] = talib.MA(hist.close, 20)
        hist["atr5"] = talib.ATR(sh_index.high, sh_index.low, sh_index.close, 5)
        hist["atr10"] = talib.ATR(hist.high, hist.low, hist.close, 10)
        hist["rsi"] = talib.RSI(hist.close, 10)
        feed[code] = hist

    if not feed:
        sys.exit("没有没有任何历史数据")
    mytest = MyBackTest(feed, trade_cal=sh_index.index)
    mytest.start()
    order_lst = mytest.ctx.broker.order_hist_lst

    if not path.exists("./report"):
        os.mkdir("./report")

    with open("./report/order_hist.json", "w") as wf:
        json.dump(order_lst, wf, indent=4, default=str)

    stats = mytest.stat
    stats.data.to_csv("./report/stat.csv")
    print("策略收益: {:.3f}%".format(stats.total_returns * 100))
    print("年化收益: {:.3f}% ".format(stats.annual_return * 100))
    print("最大回撤率: {:.3f}% ".format(stats.max_dropdown * 100))
    print("夏普比率: {:.3f}% ".format(stats.sharpe))

    plotter = Plotter(feed, stats, order_lst)
    plotter.report("./report/report.png")
`)

const template = ref(code.value)

const strategyId = ref(0)
const showModal = ref(false)
const strategyName = ref('')

const formItem = reactive({
  strategy_name: '',
})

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

const getCode = async () => {
  if (!strategyId.value) return

  try {
    const response = await request.get(`/api/strategies/${strategyId.value}/code`)
    const res = response.data

    console.log('获取策略代码返回：', res)

    if (res.code === 200 && res.success) {
      if (res.data?.code) {
        code.value = res.data.code
      } else {
        code.value = template.value
      }
    } else {
      ElMessage.warning(res.message || '暂无已保存代码，使用默认模板')
      code.value = template.value
    }
  } catch (error) {
    console.error('获取策略代码失败:', error)
    ElMessage.error('获取策略代码失败，已使用默认模板')
    code.value = template.value
  }
}

const saveCode = async () => {
  if (!strategyId.value) {
    ElMessage.warning('请先创建策略')
    return
  }

  try {
    const response = await request.put(`/api/strategies/${strategyId.value}/code`, {
      code: code.value,
    })

    const res = response.data

    console.log('保存代码返回：', res)

    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '保存成功')
    } else {
      ElMessage.error(res.message || '保存失败')
    }
  } catch (error) {
    console.error('保存代码失败:', error)
    ElMessage.error('保存代码失败，请检查后端')
  }
}

const onResetToTemplate = async () => {
  try {
    await ElMessageBox.confirm('确定要重置代码吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })

    code.value = template.value
    ElMessage.success('已重置为模板代码')
  } catch {
    // 用户取消不处理
  }
}

const ok = async () => {
  if (!formItem.strategy_name || formItem.strategy_name.trim() === '') {
    ElMessage.warning('请输入策略名称')
    return
  }

  const userId = sessionStorage.getItem('user_id')

  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  strategyName.value = formItem.strategy_name.trim()

  const params = {
    user_id: userId,
    strategy_name: strategyName.value,
    create_time: getNowTime(),
  }

  try {
    const response = await request.post('/api/strategies', params)
    const res = response.data

    console.log('创建策略返回：', res)

    if (res.code === 200 && res.success) {
      strategyId.value = res.data.strategy_id
      showModal.value = false
      ElMessage.success('创建成功')

      await saveCode()
    } else {
      ElMessage.error(res.message || '创建失败')
    }
  } catch (error) {
    console.error('创建策略失败:', error)
    ElMessage.error('出现未知错误，请重试')
  }
}

const cancel = () => {
  ElMessage.info('取消创建，返回策略列表')
  router.push({ name: 'myStrategy' })
}

const goBack = () => {
  router.push('/my_strategy')
}

onMounted(() => {
  const type = route.query.type || 'new'

  if (type === 'old') {
    strategyId.value = Number(route.query.strategy_id || 0)
    strategyName.value = route.query.strategy_name || ''

    if (!strategyId.value) {
      ElMessage.warning('策略编号不存在')
      router.push('/my_strategy')
      return
    }

    getCode()
  } else {
    showModal.value = true
  }
})
</script>

<style scoped>
.code-page {
  width: 95%;
  max-width: 1600px;
  margin: 20px auto;
  text-align: left;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

#title {
  text-align: left;
  font-size: 24px;
  font-weight: 400;
  margin: 0;
}

.subtitle {
  margin-top: 6px;
  color: #909399;
  font-size: 14px;
}

.toolbar {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.code-layout {
  width: 100%;
}

.panel {
  width: 100%;
  min-height: 500px;
  margin-bottom: 20px;
}

@media screen and (max-width: 768px) {
  .code-page {
    width: 96%;
    margin: 10px auto;
  }

  .page-header {
    align-items: flex-start;
  }

  #title {
    font-size: 20px;
  }
}
</style>
