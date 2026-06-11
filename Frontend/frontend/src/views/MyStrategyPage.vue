<template>
  <div>
    <Manage />

    <div id="my-strategy">
      <p id="title">我的策略列表</p>

      <el-divider />

      <el-button type="primary" @click="createStrategy"> 新建策略 </el-button>

      <br />
      <br />

      <el-table :data="tableData" border style="width: 100%">
        <el-table-column label="名称" min-width="160">
          <template #default="{ row }">
            <el-link type="primary" @click="toStrategy(row)">
              {{ row.name }}
            </el-link>
          </template>
        </el-table-column>

        <el-table-column prop="create_time" label="创建时间" min-width="180" />
        <el-table-column prop="last_modify_time" label="最后修改时间" min-width="180" />
        <el-table-column prop="times" label="历史回测次数" min-width="120" />

        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button type="danger" size="small" @click="deleteThis(row)"> 删除 </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '../utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import Manage from '../components/ManagePage.vue'

const router = useRouter()

const tableData = ref([])

const getData = async () => {
  const userId = sessionStorage.getItem('user_id')

  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  try {
    const response = await request.get('/api/strategies', {
      params: {
        user_id: userId,
      },
    })

    const res = response.data

    console.log('策略列表返回：', res)

    if (res.code === 200 && res.success) {
      tableData.value = res.data?.strategys || []
    } else {
      ElMessage.error(res.message || '获取策略列表失败')
    }
  } catch (error) {
    console.error('获取策略列表失败:', error)
    ElMessage.error('出现未知错误，请重试')
  }
}

const createStrategy = () => {
  router.push({
    name: 'code',
    query: {
      type: 'new',
    },
  })
}

const toStrategy = (row) => {
  router.push({
    name: 'code',
    query: {
      type: 'old',
      strategy_id: row.strategy_id,
      strategy_name: row.name,
    },
  })
}

const deleteThis = async (row) => {
  try {
    await ElMessageBox.confirm('即将删除该策略及其全部相关回测记录', '确认删除', {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
      type: 'warning',
    })

    const response = await request.delete(`/api/strategies/${row.strategy_id}`)
    const res = response.data

    console.log('删除策略返回：', res)

    if (res.code === 200 && res.success) {
      ElMessage.success('删除成功')
      tableData.value = tableData.value.filter((item) => item.strategy_id !== row.strategy_id)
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
#my-strategy {
  width: 90%;
  max-width: 1200px;
  display: block;
  margin: 30px auto;
  text-align: left;
}

#title {
  text-align: left;
  font-size: 28px;
  font-weight: 400;
  margin: 20px 0;
}
</style>
