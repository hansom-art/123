<template>
  <div class="shell">
    <aside class="sidebar" :class="{ collapsed }">
      <div class="brand">
        <span class="brand-logo" aria-hidden="true">
          <svg width="28" height="28" viewBox="0 0 24 24" fill="none">
            <path d="M12 3 2.5 8 12 13l9.5-5L12 3z" fill="currentColor" opacity="0.18" />
            <path d="M12 3 2.5 8 12 13l9.5-5L12 3z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
            <path d="M6.5 10.5V15c0 1.7 2.5 3 5.5 3s5.5-1.3 5.5-3v-4.5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
            <path d="M20.5 9v5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
          </svg>
        </span>
        <div v-if="!collapsed" class="brand-text">
          <div class="brand-title">奖助评审</div>
          <div class="brand-sub">Scholarship Review</div>
        </div>
      </div>

      <SideMenu
        :groups="menuGroups"
        :active="activeMenu"
        :collapsed="collapsed"
        @select="go"
      />

      <div class="sidebar-footer">
        <button
          type="button"
          class="collapse-btn"
          :aria-label="collapsed ? '展开侧边栏' : '折叠侧边栏'"
          :title="collapsed ? '展开侧边栏' : '折叠侧边栏'"
          @click="toggleCollapsed"
        >
          <MenuIcon :name="collapsed ? 'chevron' : 'chevron-left'" :size="18" />
          <span v-if="!collapsed" class="collapse-text">折叠菜单</span>
        </button>
      </div>
    </aside>

    <div class="content">
      <header class="topbar">
        <div class="topbar-left">
          <button
            type="button"
            class="menu-btn"
            aria-label="打开导航菜单"
            @click="drawerOpen = true"
          >
            <MenuIcon name="menu" :size="22" />
          </button>
          <div class="breadcrumb">
            <span class="crumb-home">首页</span>
            <span class="crumb-sep">/</span>
            <span class="crumb-current">{{ route.meta.title || '工作台' }}</span>
          </div>
        </div>

        <div class="topbar-right">
          <button
            type="button"
            class="icon-btn"
            :aria-label="themeAriaLabel"
            :title="themeTitle"
            @click="cycleTheme"
          >
            <MenuIcon :name="isDark ? 'sun' : 'moon'" :size="20" />
          </button>

          <el-popover
            v-model:visible="popoverVisible"
            placement="bottom-end"
            :width="340"
            trigger="click"
            @show="loadRecent"
          >
            <template #reference>
              <el-badge
                :value="unreadCount > 99 ? '99+' : unreadCount"
                :hidden="unreadCount === 0"
                class="bell-badge"
              >
                <button type="button" class="icon-btn" aria-label="消息通知">
                  <MenuIcon name="bell" :size="20" />
                </button>
              </el-badge>
            </template>
            <div class="popover-wrap">
              <div class="popover-head">
                <span class="popover-title">消息通知</span>
                <span class="popover-count">未读 {{ unreadCount }} 条</span>
              </div>
              <div v-if="recent.length === 0" class="popover-empty">暂无消息</div>
              <div v-else class="popover-list">
                <div
                  v-for="item in recent"
                  :key="item.id"
                  class="pop-item"
                  :class="{ unread: item.readFlag === 0 }"
                  @click="handleNoticeClick(item)"
                >
                  <span class="pop-dot" :class="{ active: item.readFlag === 0 }" aria-hidden="true" />
                  <div class="pop-main">
                    <div class="pop-title">{{ item.title }}</div>
                    <div class="pop-content">{{ item.content }}</div>
                    <div class="pop-time num">{{ formatDateTime(item.createdAt) }}</div>
                  </div>
                </div>
              </div>
              <div class="popover-foot">
                <el-button link type="primary" @click="openAllNotifications">查看全部</el-button>
              </div>
            </div>
          </el-popover>

          <el-dropdown trigger="click" @command="handleUserCommand">
            <div class="user-trigger" role="button" tabindex="0" aria-label="用户菜单">
              <span class="avatar" aria-hidden="true">{{ avatarText }}</span>
              <span class="user-name">{{ realName }}</span>
              <el-tag size="small" effect="light">{{ roleText }}</el-tag>
              <MenuIcon name="chevron" :size="14" />
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="password">
                  <MenuIcon name="lock" :size="16" />
                  <span class="dropdown-text">修改密码</span>
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <MenuIcon name="logout" :size="16" />
                  <span class="dropdown-text">退出登录</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="main">
        <!-- 强制改密期间不渲染子页面，避免子页面挂载后调用业务接口触发 403 -->
        <router-view v-if="!forced" />
      </main>
    </div>

    <el-drawer
      v-model="drawerOpen"
      direction="ltr"
      size="260px"
      :with-header="false"
      class="mobile-drawer"
    >
      <div class="drawer-inner">
        <div class="brand">
          <span class="brand-logo" aria-hidden="true">
            <svg width="28" height="28" viewBox="0 0 24 24" fill="none">
              <path d="M12 3 2.5 8 12 13l9.5-5L12 3z" fill="currentColor" opacity="0.18" />
              <path d="M12 3 2.5 8 12 13l9.5-5L12 3z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
              <path d="M6.5 10.5V15c0 1.7 2.5 3 5.5 3s5.5-1.3 5.5-3v-4.5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
            </svg>
          </span>
          <div class="brand-text">
            <div class="brand-title">奖助评审</div>
            <div class="brand-sub">Scholarship Review</div>
          </div>
        </div>
        <SideMenu
          :groups="menuGroups"
          :active="activeMenu"
          :collapsed="false"
          @select="handleDrawerSelect"
        />
      </div>
    </el-drawer>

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
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { changePasswordApi } from '@/api/auth'
import {
  getUnreadCount,
  listNotifications,
  markNotificationRead
} from '@/api/notification'
import { formatDateTime } from '@/utils/format'
import { setDemoPasswordChanged } from '@/utils/demo'
import MenuIcon from '@/components/MenuIcon.vue'
import SideMenu from '@/components/SideMenu.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const { realName, role, roleText } = storeToRefs(userStore)

const activeMenu = computed(() => route.path)
const forced = computed(() => userStore.mustChangePassword)
const avatarText = computed(() => {
  const name = realName.value || ''
  return name ? name.slice(-1) : '用'
})

const COLLAPSE_KEY = 'sidebarCollapsed'
const storedCollapse = localStorage.getItem(COLLAPSE_KEY)
// null 表示用户没有手动设置过，按断点自动折叠：768–1279 默认折叠，>=1280 默认展开
const manualCollapse = ref(storedCollapse === null ? null : storedCollapse === '1')
const isMobile = ref(window.innerWidth < 768)
const collapsed = ref(
  manualCollapse.value !== null ? manualCollapse.value : window.innerWidth < 1280
)
const drawerOpen = ref(false)

function toggleCollapsed() {
  collapsed.value = !collapsed.value
  manualCollapse.value = collapsed.value
  localStorage.setItem(COLLAPSE_KEY, collapsed.value ? '1' : '0')
}

function handleDrawerSelect(path) {
  drawerOpen.value = false
  go(path)
}

function handleResize() {
  isMobile.value = window.innerWidth < 768
  if (manualCollapse.value === null) {
    collapsed.value = window.innerWidth < 1280
  }
  if (!isMobile.value && drawerOpen.value) {
    drawerOpen.value = false
  }
}

watch(() => route.path, () => {
  drawerOpen.value = false
  refreshUnread()
})

const THEME_KEY = 'theme'
const THEME_ORDER = ['light', 'dark', 'auto']
function normalizeTheme(value) {
  return THEME_ORDER.includes(value) ? value : 'auto'
}
const themeMode = ref(normalizeTheme(localStorage.getItem(THEME_KEY)))
const isDark = ref(false)
const prefersDark = window.matchMedia
  ? window.matchMedia('(prefers-color-scheme: dark)')
  : null

const themeLabel = computed(
  () => ({ light: '浅色', dark: '深色', auto: '跟随系统' }[themeMode.value] || '跟随系统')
)
const themeAriaLabel = computed(() => `当前主题：${themeLabel.value}，点击切换主题`)
const themeTitle = computed(() => `主题：${themeLabel.value}（点击切换 浅色/深色/跟随系统）`)

function applyTheme() {
  const dark =
    themeMode.value === 'dark' ||
    (themeMode.value === 'auto' && !!(prefersDark && prefersDark.matches))
  isDark.value = dark
  document.documentElement.classList.toggle('dark', dark)
  document.documentElement.style.colorScheme = dark ? 'dark' : 'light'
}

function cycleTheme() {
  const index = THEME_ORDER.indexOf(themeMode.value)
  themeMode.value = THEME_ORDER[(index + 1) % THEME_ORDER.length]
  localStorage.setItem(THEME_KEY, themeMode.value)
  applyTheme()
}

function handleSchemeChange() {
  if (themeMode.value === 'auto') {
    applyTheme()
  }
}

applyTheme()

const unreadCount = ref(0)
const recent = ref([])
const popoverVisible = ref(false)
let notifyTimer = null

async function refreshUnread() {
  try {
    const data = await getUnreadCount()
    unreadCount.value = data && typeof data.count === 'number' ? data.count : 0
  } catch (e) {
    // 未读数刷新失败保持原值，不打扰用户
  }
}

async function loadRecent() {
  try {
    const list = await listNotifications({})
    recent.value = (Array.isArray(list) ? list : []).slice(0, 8)
  } catch (e) {
    recent.value = []
  }
}

function noticeRoute(item) {
  if (item.bizType === 'NOTICE') return '/publicity'
  if (item.bizType === 'APPLICATION') return role.value === 0 ? '/applications' : '/application-query'
  if (item.bizType === 'OBJECTION') return role.value === 3 ? '/notices' : '/publicity'
  return ''
}

async function handleNoticeClick(item) {
  if (item.readFlag === 0) {
    try {
      await markNotificationRead(item.id)
      item.readFlag = 1
      await refreshUnread()
    } catch (e) {
      // 标记失败不阻断跳转
    }
  }
  popoverVisible.value = false
  const target = noticeRoute(item)
  if (target) {
    router.push(target)
  }
}

function openAllNotifications() {
  popoverVisible.value = false
  router.push('/notifications')
}

const MENUS = {
  0: [
    {
      title: '我的工作台',
      items: [
        { path: '/home', label: '工作台', icon: 'home' },
        { path: '/applications', label: '我的申请', icon: 'file' },
        { path: '/publicity', label: '公示公告', icon: 'megaphone' }
      ]
    }
  ],
  2: [
    {
      title: '评审工作',
      items: [
        { path: '/home', label: '工作台', icon: 'home' },
        { path: '/application-query', label: '申请查询', icon: 'list' },
        { path: '/students', label: '学生账号', icon: 'users' },
        { path: '/stats', label: '统计看板', icon: 'chart' },
        { path: '/publicity', label: '公示公告', icon: 'megaphone' }
      ]
    }
  ],
  3: [
    {
      title: '工作台',
      items: [{ path: '/home', label: '工作台', icon: 'home' }]
    },
    {
      title: '评审管理',
      items: [
        { path: '/org', label: '组织架构', icon: 'org' },
        { path: '/projects', label: '评审项目', icon: 'award' },
        { path: '/quotas', label: '名额下达', icon: 'settings' },
        { path: '/notices', label: '公示管理', icon: 'megaphone' },
        { path: '/application-query', label: '申请查询', icon: 'list' },
        { path: '/publicity', label: '公示公告', icon: 'document' }
      ]
    },
    {
      title: '数据与系统',
      items: [
        { path: '/stats', label: '统计看板', icon: 'chart' },
        { path: '/students', label: '学生账号', icon: 'users' },
        { path: '/logs', label: '操作日志', icon: 'log' }
      ]
    }
  ]
}

const menuGroups = computed(() => MENUS[role.value] || [])

function go(path) {
  if (route.path !== path) {
    router.push(path)
  }
}

function handleUserCommand(command) {
  if (command === 'password') {
    openPasswordDialog()
  } else if (command === 'logout') {
    handleLogout()
  }
}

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
  window.addEventListener('resize', handleResize)
  if (prefersDark) {
    if (prefersDark.addEventListener) {
      prefersDark.addEventListener('change', handleSchemeChange)
    } else if (prefersDark.addListener) {
      prefersDark.addListener(handleSchemeChange)
    }
  }
  try {
    // 校验 token 并补齐班级等信息；401 由 axios 拦截器统一跳登录页
    await userStore.fetchCurrentUser()
    if (userStore.mustChangePassword) {
      openPasswordDialog()
    }
  } catch (e) {
    // 拦截器已处理提示
  }
  await refreshUnread()
  notifyTimer = window.setInterval(refreshUnread, 60000)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  if (prefersDark) {
    if (prefersDark.removeEventListener) {
      prefersDark.removeEventListener('change', handleSchemeChange)
    } else if (prefersDark.removeListener) {
      prefersDark.removeListener(handleSchemeChange)
    }
  }
  if (notifyTimer) {
    window.clearInterval(notifyTimer)
    notifyTimer = null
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
    // 记录演示账号已改密，登录页胶囊按钮不再自动填入默认密码
    setDemoPasswordChanged(userStore.userInfo && userStore.userInfo.username, true)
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
.shell {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: var(--app-bg);
}

.sidebar {
  width: 232px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--app-surface);
  border-right: 1px solid var(--app-border-light);
  transition: width 0.18s ease;
}

.sidebar.collapsed {
  width: 64px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 64px;
  padding: 0 16px;
  border-bottom: 1px solid var(--app-border-light);
}

.sidebar.collapsed .brand {
  justify-content: center;
  padding: 0;
}

.brand-logo {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  color: var(--app-primary);
  background: var(--app-primary-weak);
  flex-shrink: 0;
}

.brand-text {
  min-width: 0;
  line-height: 1.3;
}

.brand-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--app-text);
  white-space: nowrap;
}

.brand-sub {
  font-size: 10px;
  color: var(--app-text-3);
  white-space: nowrap;
}

.sidebar-footer {
  padding: 8px;
  border-top: 1px solid var(--app-border-light);
}

.collapse-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  height: 36px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--app-text-3);
  font-size: 13px;
  cursor: pointer;
}

.collapse-btn:hover {
  background: var(--app-bg);
  color: var(--app-text-2);
}

.content {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 60px;
  padding: 0 24px;
  background: var(--app-surface);
  border-bottom: 1px solid var(--app-border-light);
  flex-shrink: 0;
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.menu-btn {
  display: none;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--app-text-2);
  cursor: pointer;
  flex-shrink: 0;
}

.menu-btn:hover {
  background: var(--app-bg);
}

.drawer-inner {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  min-width: 0;
}

.crumb-home {
  color: var(--app-text-3);
}

.crumb-sep {
  color: var(--app-text-3);
}

.crumb-current {
  color: var(--app-text);
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.icon-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--app-text-2);
  cursor: pointer;
}

.icon-btn:hover {
  background: var(--app-bg);
  color: var(--app-text);
}

.bell-badge :deep(.el-badge__content) {
  border: none;
}

.popover-wrap {
  margin: -4px 0;
}

.popover-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--app-border-light);
}

.popover-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--app-text);
}

.popover-count {
  font-size: 12px;
  color: var(--app-text-3);
}

.popover-empty {
  padding: 24px 0;
  text-align: center;
  font-size: 13px;
  color: var(--app-text-3);
}

.popover-list {
  max-height: 360px;
  overflow-y: auto;
}

.pop-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px solid var(--app-border-light);
  cursor: pointer;
}

.pop-item:hover {
  background: var(--app-bg);
}

.pop-item.unread .pop-title {
  color: var(--app-primary);
}

.pop-dot {
  width: 7px;
  height: 7px;
  margin-top: 6px;
  border-radius: 50%;
  background: var(--app-border);
  flex-shrink: 0;
}

.pop-dot.active {
  background: var(--app-primary);
}

.pop-main {
  flex: 1;
  min-width: 0;
}

.pop-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--app-text);
}

.pop-content {
  margin-top: 3px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--app-text-2);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.pop-time {
  margin-top: 4px;
  font-size: 11px;
  color: var(--app-text-3);
}

.popover-foot {
  padding-top: 8px;
  text-align: center;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 8px;
  border-radius: 20px;
  cursor: pointer;
}

.user-trigger:hover {
  background: var(--app-bg);
}

.avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--app-primary-weak);
  color: var(--app-primary);
  font-size: 14px;
  font-weight: 600;
}

.user-name {
  font-size: 14px;
  color: var(--app-text);
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dropdown-text {
  margin-left: 6px;
}

.main {
  flex: 1;
  min-height: 0;
  overflow: auto;
  background: var(--app-bg);
  padding: 20px 24px;
}

.pwd-tip {
  margin-bottom: 14px;
}

.pwd-hint {
  margin-top: -4px;
  font-size: 12px;
  color: var(--app-text-3);
}

@media (max-width: 767px) {
  .sidebar {
    display: none;
  }

  .menu-btn {
    display: inline-flex;
  }

  .topbar {
    height: 56px;
    padding: 0 12px;
  }

  .main {
    padding: 12px;
  }

  .crumb-home,
  .crumb-sep {
    display: none;
  }

  .user-trigger .el-tag {
    display: none;
  }

  .user-name {
    max-width: 84px;
  }
}
</style>
