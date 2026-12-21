<template>
  <el-container class="layout">
    <el-aside width="210px" class="aside">
      <div class="brand">奖助学金评审</div>
      <el-menu :default-active="activeMenu" router class="menu">
        <el-menu-item index="/home">首页</el-menu-item>
        <el-menu-item v-if="role === 3" index="/org">组织架构</el-menu-item>
        <el-menu-item v-if="role === 3" index="/projects">评审项目</el-menu-item>
        <el-menu-item v-if="role === 3" index="/quotas">名额下达</el-menu-item>
        <el-menu-item v-if="role === 0" index="/applications">我的申请</el-menu-item>
        <el-menu-item v-if="role === 3" index="/notices">公示管理</el-menu-item>
        <el-menu-item index="/publicity">公示公告</el-menu-item>
        <el-menu-item v-if="role === 2 || role === 3" index="/application-query">
          申请查询
        </el-menu-item>
        <el-menu-item v-if="role === 2 || role === 3" index="/students">学生账号</el-menu-item>
        <el-menu-item v-if="role === 2 || role === 3" index="/stats">统计看板</el-menu-item>
        <el-menu-item v-if="role === 3" index="/logs">操作日志</el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header height="56px" class="header">
        <span class="page-title">{{ route.meta.title }}</span>
        <div class="user-area">
          <el-tag size="small" effect="light">{{ roleText }}</el-tag>
          <span class="name">{{ realName }}</span>
          <el-button link type="primary" @click="openPasswordDialog">修改密码</el-button>
          <el-button link type="danger" @click="handleLogout">退出登录</el-button>
        </div>
      </el-header>

      <el-main class="main">
        <!-- 强制改密期间不渲染子页面，避免子页面挂载后调用业务接口触发 403 -->
        <router-view v-if="!forced" />
      </el-main>
    </el-container>

    <el-dialog
      v-model="pwdVisible"
      :title="forced ? '首次登录请修改初始密码' : '修改密码'"
      width="440px"
      :close-on-click-modal="false"
      :close-on-press-escape="!forced"
      :show-close="!forced"
      @closed="resetPasswordForm"
    >
      <el-alert
        v-if="forced"
        type="warning"
        :closable="false"
        show-icon
        class="pwd-tip"
        title="首次登录或密码被管理员重置后，需先修改初始密码才能继续使用系统。"
      />
      <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="90px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input
            v-model="pwdForm.oldPassword"
            type="password"
            show-password
            autocomplete="current-password"
            placeholder="默认初始密码为 123456"
          />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="pwdForm.newPassword"
            type="password"
            show-password
            autocomplete="new-password"
            placeholder="6-20 位，需同时包含字母和数字"
          />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input
            v-model="pwdForm.confirmPassword"
            type="password"
            show-password
            autocomplete="new-password"
            placeholder="再次输入新密码"
          />
        </el-form-item>
      </el-form>
      <div class="pwd-hint">修改成功后需要重新登录，旧 token 立即失效。</div>
      <template #footer>
        <el-button v-if="!forced" @click="pwdVisible = false">取消</el-button>
        <el-button type="primary" :loading="pwdSaving" @click="handleChangePassword">
          修改密码并重新登录
        </el-button>
      </template>
    </el-dialog>
  </el-container>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { changePasswordApi } from '@/api/auth'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const { realName, role, roleText } = storeToRefs(userStore)

const activeMenu = computed(() => route.path)
const forced = computed(() => userStore.mustChangePassword)

const pwdVisible = ref(false)
const pwdSaving = ref(false)
const pwdFormRef = ref(null)
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (!value) return callback()
        if (value.length < 6 || value.length > 20) {
          return callback(new Error('新密码长度需为 6-20 位'))
        }
        if (/\s/.test(value)) {
          return callback(new Error('新密码不能包含空格'))
        }
        if (!/[A-Za-z]/.test(value) || !/[0-9]/.test(value)) {
          return callback(new Error('新密码必须同时包含字母和数字'))
        }
        const info = userStore.userInfo || {}
        if (value === info.username || (info.studentNo && value === info.studentNo)) {
          return callback(new Error('新密码不能与账号或学号相同'))
        }
        if (value === pwdForm.oldPassword) {
          return callback(new Error('新密码不能与原密码相同'))
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== pwdForm.newPassword) {
          return callback(new Error('两次输入的新密码不一致'))
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

onMounted(async () => {
  try {
    // 校验 token 并补齐班级等信息；401 由 axios 拦截器统一跳登录页
    await userStore.fetchCurrentUser()
    if (userStore.mustChangePassword) {
      openPasswordDialog()
    }
  } catch (e) {
    // 拦截器已处理提示
  }
})

function openPasswordDialog() {
  pwdForm.oldPassword = ''
  pwdForm.newPassword = ''
  pwdForm.confirmPassword = ''
  pwdVisible.value = true
}

function resetPasswordForm() {
  pwdForm.oldPassword = ''
  pwdForm.newPassword = ''
  pwdForm.confirmPassword = ''
  if (pwdFormRef.value) {
    pwdFormRef.value.clearValidate()
  }
}

async function handleChangePassword() {
  if (!pwdFormRef.value) return
  try {
    await pwdFormRef.value.validate()
  } catch (e) {
    return
  }
  pwdSaving.value = true
  try {
    await changePasswordApi({
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword
    })
    ElMessage.success('密码已修改，请重新登录')
    pwdVisible.value = false
    userStore.logout()
    router.replace('/login')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    pwdSaving.value = false
  }
}

function handleLogout() {
  userStore.logout()
  router.replace('/login')
}
</script>

<style scoped>
.layout {
  height: 100vh;
}

.aside {
  background: #1f2d3d;
  display: flex;
  flex-direction: column;
}

.brand {
  height: 56px;
  line-height: 56px;
  text-align: center;
  color: #fff;
  font-size: 16px;
  letter-spacing: 1px;
  background: #18222c;
}

.menu {
  border-right: none;
  background: transparent;
  flex: 1;
}

.menu :deep(.el-menu-item) {
  color: var(--app-text-3);
}

.menu :deep(.el-menu-item:hover) {
  background: #263445;
  color: #fff;
}

.menu :deep(.el-menu-item.is-active) {
  background: var(--app-primary);
  color: #fff;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid var(--app-border);
}

.page-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--app-text);
}

.user-area {
  display: flex;
  align-items: center;
  gap: 12px;
}

.name {
  font-size: 14px;
  color: var(--app-text-2);
}

.main {
  background: var(--app-bg);
  padding: 16px;
}

.pwd-tip {
  margin-bottom: 14px;
}

.pwd-hint {
  margin-top: -4px;
  font-size: 12px;
  color: var(--app-text-3);
}
</style>
