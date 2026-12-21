<template>
  <div class="login-page">
    <section class="brand-panel" aria-hidden="true">
      <div class="brand-inner">
        <div class="brand-top">
          <span class="brand-mark">
            <svg width="36" height="36" viewBox="0 0 24 24" fill="none">
              <path d="M12 3 2.5 8 12 13l9.5-5L12 3z" fill="#fff" opacity="0.2" />
              <path d="M12 3 2.5 8 12 13l9.5-5L12 3z" stroke="#fff" stroke-width="1.6" stroke-linejoin="round" />
              <path d="M6.5 10.5V15c0 1.7 2.5 3 5.5 3s5.5-1.3 5.5-3v-4.5" stroke="#fff" stroke-width="1.6" stroke-linecap="round" />
            </svg>
          </span>
          <span class="brand-name">奖助学金评审流程管理系统</span>
        </div>

        <div class="brand-copy">
          <h1 class="brand-title">申请 · 审核 · 公示 · 异议<br />全流程留痕</h1>
          <p class="brand-sub">面向院系的奖助学金与家庭经济困难认定评审流程系统</p>
        </div>

        <svg class="brand-art" viewBox="0 0 420 260" fill="none" role="img" aria-label="评审流程示意">
          <rect x="40" y="26" width="190" height="210" rx="14" fill="#fff" opacity="0.08" />
          <rect x="40" y="26" width="190" height="210" rx="14" stroke="#fff" stroke-opacity="0.55" stroke-width="2" />
          <rect x="62" y="56" width="92" height="10" rx="5" fill="#fff" opacity="0.55" />
          <rect x="62" y="84" width="146" height="8" rx="4" fill="#fff" opacity="0.3" />
          <rect x="62" y="104" width="128" height="8" rx="4" fill="#fff" opacity="0.3" />
          <rect x="62" y="124" width="140" height="8" rx="4" fill="#fff" opacity="0.3" />
          <rect x="62" y="144" width="100" height="8" rx="4" fill="#fff" opacity="0.3" />
          <rect x="62" y="176" width="70" height="28" rx="8" fill="#fff" opacity="0.16" stroke="#fff" stroke-opacity="0.5" stroke-width="1.5" />
          <circle cx="268" cy="132" r="30" fill="#fff" opacity="0.14" stroke="#fff" stroke-opacity="0.75" stroke-width="2" />
          <path d="m255 132 9 9 17-19" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" />
          <circle cx="330" cy="74" r="24" fill="#fff" opacity="0.12" stroke="#F4D58D" stroke-width="2" />
          <path d="m330 60 4 9 10 1-7 7 2 10-9-5-9 5 2-10-7-7 10-1 4-9z" fill="#F4D58D" opacity="0.85" />
          <path d="m317 95-6 26 19-10 19 10-6-26" stroke="#F4D58D" stroke-width="2" stroke-linejoin="round" opacity="0.8" />
          <path d="M240 132h-32" stroke="#fff" stroke-opacity="0.45" stroke-width="2" stroke-dasharray="5 6" />
          <path d="M300 100 258 110" stroke="#fff" stroke-opacity="0.45" stroke-width="2" stroke-dasharray="5 6" />
        </svg>

        <ul class="points">
          <li>
            <span class="point-icon"><MenuIcon name="lock" :size="18" /></span>
            <span>学号脱敏公示，仅展示 ******2102</span>
          </li>
          <li>
            <span class="point-icon"><MenuIcon name="megaphone" :size="18" /></span>
            <span>5 个工作日自动公示，到期自动结束</span>
          </li>
          <li>
            <span class="point-icon"><MenuIcon name="shield" :size="18" /></span>
            <span>异议可改判并回退名额，全程留痕</span>
          </li>
        </ul>
      </div>
    </section>

    <section class="form-panel">
      <div class="form-wrap">
        <div class="mobile-brand">
          <span class="brand-mark light">
            <svg width="30" height="30" viewBox="0 0 24 24" fill="none">
              <path d="M12 3 2.5 8 12 13l9.5-5L12 3z" fill="currentColor" opacity="0.18" />
              <path d="M12 3 2.5 8 12 13l9.5-5L12 3z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
              <path d="M6.5 10.5V15c0 1.7 2.5 3 5.5 3s5.5-1.3 5.5-3v-4.5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
            </svg>
          </span>
          <span>奖助学金评审流程管理系统</span>
        </div>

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

        <el-collapse v-model="demoActive" class="demo-collapse">
          <el-collapse-item title="演示账号" name="demo">
            <div class="demo-list">
              <div v-for="item in demoAccounts" :key="item.username" class="demo-row">
                <span class="demo-role">{{ item.role }}</span>
                <span class="demo-account num">{{ item.username }}</span>
                <el-button link type="primary" @click="fillDemo(item.username)">填入</el-button>
              </div>
            </div>
            <p class="demo-note">
              初始密码 123456，首次登录需修改密码；本机库中账号密码可能已被修改
            </p>
          </el-collapse-item>
        </el-collapse>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { getCaptchaApi } from '@/api/auth'
import MenuIcon from '@/components/MenuIcon.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const REMEMBER_KEY = 'remember_username'

const formRef = ref(null)
const loading = ref(false)
const remember = ref(false)
const errorMessage = ref('')
const demoActive = ref('')

const showCaptcha = ref(false)
const captchaLoading = ref(false)
const captcha = reactive({ id: '', image: '' })
const form = reactive({
  username: '',
  password: '',
  captchaCode: ''
})

const demoAccounts = [
  { role: '学生', username: '2224012101' },
  { role: '辅导员', username: 'teacher01' },
  { role: '管理员', username: 'admin01' }
]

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
  const saved = localStorage.getItem(REMEMBER_KEY)
  if (saved) {
    form.username = saved
    remember.value = true
  }
})

function fillDemo(username) {
  form.username = username
  form.password = '123456'
  errorMessage.value = ''
  if (formRef.value) {
    formRef.value.clearValidate()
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
  min-height: 100vh;
  background: var(--app-bg);
}

.brand-panel {
  width: 44%;
  min-width: 420px;
  padding: 48px 56px;
  display: flex;
  align-items: center;
  background:
    radial-gradient(circle at 82% 12%, rgba(255, 255, 255, 0.14) 0, transparent 26%),
    radial-gradient(circle at 12% 86%, rgba(244, 213, 141, 0.16) 0, transparent 30%),
    linear-gradient(140deg, #163F80 0%, #1E5BB8 100%);
  color: #fff;
}

.brand-inner {
  width: 100%;
  max-width: 560px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 26px;
}

.brand-top {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.14);
  flex-shrink: 0;
}

.brand-mark.light {
  width: 38px;
  height: 38px;
  color: var(--app-primary);
  background: var(--app-primary-weak);
}

.brand-name {
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.brand-title {
  margin: 0;
  font-size: 34px;
  line-height: 1.35;
  font-weight: 700;
  letter-spacing: 1px;
}

.brand-sub {
  margin: 12px 0 0;
  font-size: 14px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.78);
}

.brand-art {
  width: 100%;
  max-width: 420px;
  height: auto;
}

.points {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.points li {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.92);
}

.point-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.14);
  flex-shrink: 0;
}

.form-panel {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 24px;
  background: var(--app-surface);
}

.form-wrap {
  width: 100%;
  max-width: 390px;
}

.mobile-brand {
  display: none;
}

.title {
  margin: 0;
  font-size: 26px;
  font-weight: 600;
  color: var(--app-text);
}

.subtitle {
  margin: 10px 0 28px;
  font-size: 13px;
  color: var(--app-text-2);
}

.captcha-row {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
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

.demo-collapse {
  margin-top: 22px;
  border-top: 1px solid var(--app-border-light);
  border-bottom: none;
}

.demo-collapse :deep(.el-collapse-item__header) {
  font-size: 13px;
  color: var(--app-text-2);
  border-bottom: none;
}

.demo-collapse :deep(.el-collapse-item__wrap) {
  border-bottom: none;
}

.demo-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.demo-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 10px;
  border: 1px solid var(--app-border-light);
  border-radius: var(--app-radius-s);
  background: var(--app-bg);
}

.demo-role {
  min-width: 52px;
  font-size: 12px;
  color: var(--app-text-2);
}

.demo-account {
  flex: 1;
  font-size: 13px;
  color: var(--app-text);
}

.demo-note {
  margin: 10px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--app-text-3);
}

@media (max-width: 959px) {
  .brand-panel {
    display: none;
  }

  .form-panel {
    padding: 32px 20px;
  }

  .mobile-brand {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 24px;
    font-size: 16px;
    font-weight: 600;
    color: var(--app-primary);
  }
}
</style>
