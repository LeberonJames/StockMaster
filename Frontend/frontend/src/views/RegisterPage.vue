<template>
  <div>
    <p class="title">欢迎注册量化交易策略研究平台</p>

    <div class="form">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="用户名" prop="userName">
          <el-input v-model="form.userName" />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" show-password />
        </el-form-item>

        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="form.confirmPassword" show-password />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="submitForm"> 注 册 </el-button>

          <el-button @click="goLogin"> 返 回 登 录 </el-button>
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
  confirmPassword: '',
})

const validateConfirmPassword = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  userName: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度应为 3-20 位', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度应为 6-20 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' },
  ],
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
    const response = await request.post('/api/auth/register', params)
    const res = response.data

    console.log('注册返回：', res)

    if (res.code === 200 && res.success) {
      ElMessage.success(res.message || '注册成功')
      router.push('/login')
    } else {
      ElMessage.error(res.message || '注册失败')
    }
  } catch (error) {
    console.error('注册请求失败:', error)
    ElMessage.error('无法连接服务器，请检查后端')
  }
}

const goLogin = () => {
  router.push('/login')
}
</script>

<style scoped>
.form {
  width: 500px;
  margin-left: auto;
  margin-right: auto;
  margin-top: 2%;
}

.title {
  margin-left: auto;
  margin-right: auto;
  margin-top: 10%;
  padding-bottom: 60px;
  font-size: 40px;
  font-family: 'Times New Roman', Times, serif;
}
</style>
