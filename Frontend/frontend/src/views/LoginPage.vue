<template>
  <div class="login-page">
    <div class="login-card">
      <h1 class="title">欢迎登录量化交易策略研究平台</h1>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px" class="login-form">
        <el-form-item label="用户名" prop="userName">
          <el-input v-model="form.userName" placeholder="请输入用户名" />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" placeholder="请输入密码" show-password />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="submitForm">登 录</el-button>
          <el-button @click="goRegister">注 册</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import request from '../utils/request'
import { ElMessage } from 'element-plus'

const router = useRouter()
const formRef = ref()

const form = reactive({
  userName: '',
  password: '',
})

const rules = {
  userName: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const submitForm = async () => {
  if (!formRef.value) return

  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const params = {
    user: form.userName,
    password: form.password,
  }

  try {
    const response = await request.post('/api/auth/login', params)
    const res = response.data

    console.log('登录返回：', res)

    if (res.code === 200 && res.success) {
      const role = String(res.data.role || 'USER').toUpperCase()
      sessionStorage.setItem('user_id', res.data.user_id)
      sessionStorage.setItem('user_name', res.data.user_name)
      sessionStorage.setItem('user_role', role)

      ElMessage.success(res.message || '登录成功')
      if (role === 'ADMIN') {
        router.push('/admin')
      } else {
        router.push('/my_strategy')
      }
    } else {
      ElMessage.error(res.message || '用户名或密码错误')
    }
  } catch (error) {
    console.error('请求失败:', error)
    ElMessage.error('无法连接服务器，请检查后端')
  }
}

const goRegister = () => {
  router.push('/register')
}
</script>

<style scoped>
.login-page {
  width: 100%;
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background-color: #ffffff;
}

.login-card {
  width: 620px;
  max-width: 90%;
  text-align: center;
  transform: translateY(-40px);
}

.title {
  margin: 0 0 60px 0;
  font-size: 40px;
  font-weight: 400;
  color: #2c3e50;
  font-family: 'Times New Roman', 'Microsoft YaHei', sans-serif;
  white-space: nowrap;
}

.login-form {
  width: 520px;
  max-width: 100%;
  margin: 0 auto;
  text-align: left;
}

:deep(.el-form-item__content) {
  justify-content: flex-start;
}

:deep(.el-input) {
  width: 100%;
}

@media screen and (max-width: 768px) {
  .login-card {
    width: 90%;
    transform: translateY(-20px);
  }

  .title {
    font-size: 28px;
    white-space: normal;
    line-height: 1.4;
    margin-bottom: 40px;
  }

  .login-form {
    width: 100%;
  }
}
</style>
