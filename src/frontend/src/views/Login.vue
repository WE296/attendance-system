<template>
  <div class="login-container">
    <div class="login-card">
      <h1 class="login-title">🏢 企业员工考勤与请假系统</h1>
      <p class="login-subtitle">请登录您的账号</p>
      <el-form ref="formRef" :model="form" :rules="rules" size="large" @submit.prevent="handleLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名 / 工号" :prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" :prefix-icon="Lock" show-password @keyup.enter="handleLogin" />
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="rememberMe">记住用户名</el-checkbox>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" class="login-btn" @click="handleLogin">
            {{ loading ? '登录中...' : '登 录' }}
          </el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { login } from '@/api/index'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  username: localStorage.getItem('rememberedUser') || '',
  password: ''
})
const rememberMe = ref(!!form.username)
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const handleLogin = async () => {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch { return }

  loading.value = true
  try {
    const result = await login(form)
    localStorage.setItem('token', result.token)
    if (rememberMe.value) localStorage.setItem('rememberedUser', form.username)
    else localStorage.removeItem('rememberedUser')
    localStorage.setItem('userId', result.userId)
    localStorage.setItem('username', result.username)
    localStorage.setItem('realName', result.realName)
    localStorage.setItem('role', result.role)
    ElMessage.success(`欢迎回来，${result.realName}！`)
    router.push('/dashboard')
  } catch { /* handled by interceptor */ }
  finally { loading.value = false }
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.login-card {
  width: 400px;
  padding: 40px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 20px 60px rgba(0,0,0,0.15);
}
.login-title { text-align: center; font-size: 20px; margin-bottom: 4px; color: #303133; }
.login-subtitle { text-align: center; font-size: 14px; color: #909399; margin-bottom: 32px; }
.login-btn { width: 100%; }
</style>
