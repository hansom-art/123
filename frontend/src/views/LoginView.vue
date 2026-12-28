<template>
  <div class="login-page">
    <header class="brand-header">
      <span class="brand-logo" aria-hidden="true">
        <svg width="22" height="22" viewBox="0 0 24 24" fill="none">
          <path d="M12 3 2.5 8 12 13l9.5-5L12 3z" fill="currentColor" opacity="0.18" />
          <path d="M12 3 2.5 8 12 13l9.5-5L12 3z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
          <path d="M6.5 10.5V15c0 1.7 2.5 3 5.5 3s5.5-1.3 5.5-3v-4.5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
        </svg>
      </span>
      <h1 class="brand-heading">奖助学金评审流程管理系统</h1>
    </header>

    <section class="login-card">
      <h2 class="title">欢迎登录</h2>
      <p class="subtitle">请使用学号 / 工号登录</p>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="0"
        @submit.prevent
        @keyup.enter="handleLogin"
      >
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="学号 / 工号"
            size="large"
            clearable
            autocomplete="username"
            aria-label="用户名"
          >
            <template #prefix>
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <circle cx="12" cy="8" r="3.5" />
                <path d="M5 20c0-3.5 3-6 7-6s7 2.5 7 6" />
              </svg>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            ref="passwordInputRef"
            v-model="form.password"
            type="password"
            placeholder="密码"
            size="large"
            show-password
            autocomplete="current-password"
            aria-label="密码"
          >
            <template #prefix>
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <rect x="5" y="10" width="14" height="10" rx="2" />
                <path d="M8 10V7.5a4 4 0 0 1 8 0V10" />
              </svg>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item v-if="showCaptcha" prop="captchaCode">
          <div class="captcha-row">
            <el-input
              v-model="form.captchaCode"
              maxlength="4"
              placeholder="验证码"
              size="large"
              autocomplete="off"
              aria-label="验证码"
            />
            <img
              v-if="captcha.image"
              :src="captcha.image"
              alt="图形验证码"
              class="captcha-img"
              title="点击刷新验证码"
              @click="loadCaptcha"
            />
            <el-button link type="primary" :loading="captchaLoading" @click="loadCaptcha">
              换一张
            </el-button>
          </div>
        </el-form-item>

        <div class="form-row">
          <el-checkbox v-model="remember">记住账号</el-checkbox>
          <span class="form-tip">仅在本机保存账号，不保存密码</span>
        </div>

        <el-button
          type="primary"
          size="large"
          class="login-btn"
          :loading="loading"
          @click="handleLogin"
        >
          登 录
        </el-button>
      </el-form>

      <el-alert
        v-if="errorMessage"
        :title="errorMessage"
        type="error"
        show-icon
        :closable="false"
        class="login-error"
      />

      <div class="demo-block">
        <p class="demo-label">演示账号 · 点击填入，初始密码 123456</p>
        <div class="demo-pills">
          <button
            v-for="item in demoAccounts"
            :key="item.username"
            type="button"
            class="demo-pill"
            :title="changedAccounts[item.username] ? '该账号已改密，点击只填入账号' : '点击填入账号和初始密码'"
            @click="fillDemo(item.username)"
          >
            {{ item.role }} {{ item.username }}
          </button>
        </div>
        <p v-if="hasChangedDemo" class="demo-hint">
          已改密的演示账号仅填入账号，请输入新密码（管理员重置后密码恢复为 123456）
        </p>
      </div>

      <footer class="login-footer">
        <span>学号脱敏公示</span>
        <i aria-hidden="true"></i>
        <span>名额不超发</span>
        <i aria-hidden="true"></i>
        <span>全程留痕</span>
      </footer>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { getCaptchaApi } from '@/api/auth'
import {
  DEMO_ACCOUNTS,
  DEMO_PASSWORD,
  isDemoPasswordChanged,
  setDemoPasswordChanged
} from '@/utils/demo'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const REMEMBER_KEY = 'remember_username'

const formRef = ref(null)
const passwordInputRef = ref(null)
const loading = ref(false)
const remember = ref(false)
const errorMessage = ref('')

const showCaptcha = ref(false)
const captchaLoading = ref(false)
const captcha = reactive({ id: '', image: '' })
const form = reactive({
  username: '',
  password: '',
  captchaCode: ''
})

const demoAccounts = DEMO_ACCOUNTS
const changedAccounts = reactive({})
const hasChangedDemo = computed(() => demoAccounts.some((item) => changedAccounts[item.username]))

function refreshDemoState() {
  demoAccounts.forEach((item) => {
    changedAccounts[item.username] = isDemoPasswordChanged(item.username)
  })
}

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  captchaCode: [
    {
      validator: (rule, value, callback) => {
        if (!showCaptcha.value) return callback()
        if (!value || !value.trim()) return callback(new Error('请输入验证码'))
        callback()
      },
      trigger: 'blur'
    }
  ]
}

async function loadCaptcha() {
  captchaLoading.value = true
  try {
    const data = await getCaptchaApi()
    captcha.id = data.captchaId
    captcha.image = data.image
    form.captchaCode = ''
  } catch (e) {
    errorMessage.value = e.message || '验证码加载失败，请重试'
  } finally {
    captchaLoading.value = false
  }
}

onMounted(() => {
  refreshDemoState()
  const saved = localStorage.getItem(REMEMBER_KEY)
  if (saved) {
    form.username = saved
    remember.value = true
  }
})

function fillDemo(username) {
  const changed = !!changedAccounts[username]
  form.username = username
  form.password = changed ? '' : DEMO_PASSWORD
  errorMessage.value = ''
  if (formRef.value) {
    formRef.value.clearValidate()
  }
  if (changed) {
    ElMessage.info('该演示账号已改密，请输入新密码')
    if (passwordInputRef.value) {
      passwordInputRef.value.focus()
    }
  }
}

async function handleLogin() {
  if (!formRef.value) return

  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }

  errorMessage.value = ''
  loading.value = true
  try {
    const username = form.username.trim()
    const payload = { username, password: form.password }
    if (showCaptcha.value) {
      payload.captchaId = captcha.id
      payload.captchaCode = form.captchaCode.trim()
    }
    await userStore.login(payload)
    // 成功登录即说明该密码有效：非默认密码记为已改密，默认密码则清除标记
    setDemoPasswordChanged(username, form.password !== DEMO_PASSWORD)
    if (remember.value) {
      localStorage.setItem(REMEMBER_KEY, username)
    } else {
      localStorage.removeItem(REMEMBER_KEY)
    }
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/home'
    router.replace(redirect)
  } catch (e) {
    errorMessage.value = e.message || '登录失败'
    if (errorMessage.value.includes('验证码')) {
      showCaptcha.value = true
      await loadCaptcha()
    } else if (showCaptcha.value) {
      // 每次失败都刷新验证码，避免图片过期或复用
      await loadCaptcha()
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 40px 24px;
  background: var(--app-bg);
}

.brand-header {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-bottom: 24px;
}

.brand-logo {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 10px;
  color: var(--app-primary);
  background: var(--app-primary-weak);
  flex-shrink: 0;
}

.brand-heading {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--app-text);
}

.login-card {
  width: 100%;
  max-width: 420px;
  padding: 32px 32px 24px;
  background: var(--app-surface);
  border: 1px solid var(--app-border-light);
  border-radius: var(--app-radius-l);
  box-shadow: var(--app-shadow-2);
}

.title {
  margin: 0;
  font-size: 24px;
  font-weight: 600;
  color: var(--app-text);
}

.subtitle {
  margin: 8px 0 24px;
  font-size: 13px;
  color: var(--app-text-2);
}

.captcha-row {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}

.captcha-row :deep(.el-input) {
  flex: 1;
  min-width: 0;
}

.captcha-row :deep(.el-button) {
  flex-shrink: 0;
}

.captcha-img {
  width: 120px;
  height: 40px;
  border-radius: 8px;
  border: 1px solid var(--app-border-light);
  cursor: pointer;
  flex-shrink: 0;
  background: var(--app-primary-weak);
}

.form-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin: -4px 0 18px;
}

.form-tip {
  font-size: 12px;
  color: var(--app-text-3);
}

.login-btn {
  width: 100%;
  height: 44px;
  font-size: 15px;
}

.login-error {
  margin-top: 16px;
}

.demo-block {
  margin-top: 20px;
}

.demo-label {
  margin: 0 0 10px;
  font-size: 12px;
  color: var(--app-text-3);
}

.demo-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.demo-pill {
  height: 28px;
  padding: 0 12px;
  border: 1px solid var(--app-border);
  border-radius: 999px;
  background: var(--app-surface);
  font-size: 12px;
  color: var(--app-text-2);
  cursor: pointer;
  transition: border-color 0.15s, color 0.15s;
}

.demo-pill:hover {
  border-color: var(--app-primary);
  color: var(--app-primary);
}

.demo-pill:focus-visible {
  outline: 2px solid var(--app-primary);
  outline-offset: 2px;
}

.demo-hint {
  margin: 8px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--app-text-3);
}

.login-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid var(--app-border-light);
  font-size: 12px;
  color: var(--app-text-3);
}

.login-footer i {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: var(--app-border);
  flex-shrink: 0;
}

@media (max-width: 480px) {
  .login-page {
    padding: 24px 16px;
  }

  .brand-heading {
    font-size: 14px;
  }

  .login-card {
    padding: 24px 20px 20px;
  }
}
</style>
