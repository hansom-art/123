<template>
  <div class="login-page">
    <el-card class="login-card" shadow="always">
      <h2 class="title">奖助学金评审流程管理系统</h2>
      <p class="subtitle">请使用学号 / 工号登录</p>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="0"
        @keyup.enter="handleLogin"
      >
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="用户名"
            size="large"
            clearable
          />
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码"
            size="large"
            show-password
          />
        </el-form-item>

        <el-form-item>
          <el-button
            type="primary"
            size="large"
            class="login-btn"
            :loading="loading"
            @click="handleLogin"
          >
            登 录
          </el-button>
        </el-form-item>
      </el-form>

      <p class="hint">
        测试账号（初始密码 123456，首次登录需修改密码）：学生 2224012101 / 2224012103 · 辅导员 teacher01 · 管理员 admin01
      </p>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  if (!formRef.value) return

  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }

  loading.value = true
  try {
    await userStore.login({ username: form.username.trim(), password: form.password })
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/home'
    router.replace(redirect)
  } catch (e) {
    ElMessage.error(e.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100%;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #e8f0ff 0%, var(--app-bg) 55%, #eef7f1 100%);
}

.login-card {
  width: 400px;
  padding: 12px 8px;
  border-radius: 12px;
}

.title {
  margin: 8px 0 4px;
  font-size: 20px;
  text-align: center;
  color: var(--app-text);
}

.subtitle {
  margin: 0 0 24px;
  font-size: 13px;
  text-align: center;
  color: var(--app-text-3);
}

.login-btn {
  width: 100%;
}

.hint {
  margin: 4px 0 0;
  font-size: 12px;
  text-align: center;
  color: var(--app-text-3);
}
</style>
