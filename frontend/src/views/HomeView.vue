<template>
  <div class="home">
    <el-card shadow="never" class="welcome-card">
      <div class="welcome-row">
        <div>
          <h2 class="welcome">{{ greeting }}，{{ realName || '同学' }}</h2>
          <p class="tip">{{ roleTip }}</p>
        </div>
        <el-tag effect="light" size="large">{{ roleText }}</el-tag>
      </div>
    </el-card>

    <!-- 学生工作台 -->
    <template v-if="role === 0">
      <div class="cards">
        <el-card shadow="never" class="stat-card" v-loading="loading.studentProjects">
          <div class="stat-label">当前可申请项目</div>
          <div class="stat-value num">{{ studentStats.openProjectCount }}</div>
          <div class="stat-sub">
            {{ studentStats.openProjectCount ? '申请期内可提交，同一项目只能保留一条有效申请' : '当前没有处于申请期的项目' }}
          </div>
        </el-card>
        <el-card shadow="never" class="stat-card" v-loading="loading.studentApplications">
          <div class="stat-label">我的申请</div>
          <div class="stat-value num">{{ studentStats.applicationTotal }}</div>
          <div class="stat-sub tags">
            <el-tag v-for="item in applicationStatusList" :key="item.value" :type="item.type" effect="light" size="small">
              {{ item.label }} {{ item.count }}
            </el-tag>
          </div>
        </el-card>
        <el-card shadow="never" class="stat-card" v-loading="loading.poverty">
          <div class="stat-label">当前认定等级</div>
          <div class="stat-value">
            {{ studentStats.certText }}
            <span v-if="studentStats.certYear" class="stat-year">{{ studentStats.certYear }}</span>
          </div>
          <div class="stat-sub">
            <template v-if="!studentStats.certText">
              尚未通过家庭经济困难认定
              <el-button link type="primary" @click="go('/applications')">去申请</el-button>
            </template>
            <template v-else>建档公示结束后的认定结果</template>
          </div>
        </el-card>
      </div>
      <el-card shadow="never" class="quick-card">
        <template #header><span class="card-title">快捷入口</span></template>
        <div class="quick-actions">
          <el-button type="primary" @click="go('/applications')">我的申请</el-button>
          <el-button @click="go('/publicity')">公示公告</el-button>
        </div>
      </el-card>
    </template>

    <!-- 辅导员 / 管理员工作台 -->
    <template v-else>
      <div class="cards">
        <el-card shadow="never" class="stat-card" v-loading="loading.dashboard">
          <div class="stat-label">待处理申请</div>
          <div class="stat-value num">{{ dashboardStats.pendingTotal }}</div>
          <div class="stat-sub">已提交 {{ dashboardStats.submittedTotal }} · 待审核 {{ dashboardStats.pendingTotalRaw }}</div>
        </el-card>
        <el-card shadow="never" class="stat-card" v-loading="loading.dashboard">
          <div class="stat-label">已通过 / 申请总数</div>
          <div class="stat-value num">{{ dashboardStats.approvedTotal }} / {{ dashboardStats.applicationTotal }}</div>
          <div class="stat-sub">公示中 {{ dashboardStats.publicizingTotal }} · 驳回 {{ dashboardStats.rejectedTotal }}</div>
        </el-card>
        <el-card shadow="never" class="stat-card" v-loading="loading.dashboard">
          <div class="stat-label">名额使用</div>
          <div class="stat-value num">{{ dashboardStats.quotaUsed }} / {{ dashboardStats.quotaTotal }}</div>
          <el-progress
            :percentage="dashboardStats.usageRate ?? 0"
            :stroke-width="8"
            :show-text="false"
            class="stat-progress"
          />
          <div class="stat-sub">{{ dashboardStats.rateText }}</div>
        </el-card>
        <el-card v-if="role === 2" shadow="never" class="stat-card" v-loading="loading.objections">
          <div class="stat-label">待处理申诉</div>
          <div class="stat-value num">{{ objectionPending }}</div>
          <div class="stat-sub">本系学生公示期内的申诉</div>
        </el-card>
      </div>
      <el-card shadow="never" class="quick-card">
        <template #header><span class="card-title">快捷入口</span></template>
        <div class="quick-actions">
          <el-button type="primary" @click="go('/application-query')">申请查询</el-button>
          <el-button @click="go('/stats')">统计看板</el-button>
          <template v-if="role === 3">
            <el-button @click="go('/projects')">评审项目</el-button>
            <el-button @click="go('/quotas')">名额下达</el-button>
            <el-button @click="go('/notices')">公示管理</el-button>
            <el-button @click="go('/students')">学生账号</el-button>
          </template>
          <el-button v-if="role === 2" @click="go('/notices')">申诉处理</el-button>
          <el-button @click="go('/publicity')">公示公告</el-button>
        </div>
      </el-card>
    </template>

    <el-card shadow="never" class="notice-card" v-loading="loading.notices">
      <template #header>
        <div class="card-head">
          <span class="card-title">最近公示</span>
          <el-button link type="primary" @click="go('/publicity')">查看全部</el-button>
        </div>
      </template>
      <div v-if="recentNotices.length" class="notice-list">
        <div v-for="item in recentNotices" :key="item.id" class="notice-item" @click="go('/publicity')">
          <span class="notice-name">{{ item.projectName }}</span>
          <el-tag :type="item.status === 0 ? 'warning' : 'success'" effect="light" size="small">
            {{ item.statusText }}
          </el-tag>
          <span class="notice-period num">{{ formatDateRange(item.startDate, item.endDate) }}</span>
        </div>
      </div>
      <div v-else class="empty-text">暂无公示信息</div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { listProjects } from '@/api/project'
import { myApplications } from '@/api/application'
import { myPovertyCert } from '@/api/poverty'
import { getDashboard } from '@/api/stats'
import { listObjections } from '@/api/objection'
import { listNotices } from '@/api/notice'
import { APPLICATION_STATUS_OPTIONS, applicationStatusType } from '@/utils/dict'
import { formatDateRange } from '@/utils/format'

const router = useRouter()
const userStore = useUserStore()
const { realName, role, roleText, className, departmentName } = storeToRefs(userStore)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 12) return '上午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const roleTip = computed(() => {
  if (role.value === 0) {
    return className.value ? `所属班级：${className.value}` : '账号缺少班级信息，请联系管理员'
  }
  if (role.value === 2) {
    return departmentName.value
      ? `辅导员 · ${departmentName.value} · 可管理本系全部班级与申诉`
      : '辅导员 · 未分配系，请联系管理员'
  }
  if (role.value === 3) {
    return '院系管理员：维护项目、下达名额、管理公示与账号'
  }
  return ''
})

const loading = reactive({
  studentProjects: false,
  studentApplications: false,
  poverty: false,
  dashboard: false,
  objections: false,
  notices: false
})

const studentStats = reactive({
  openProjectCount: 0,
  applicationTotal: 0,
  statusCounts: {},
  certText: '',
  certYear: ''
})

const applicationStatusList = computed(() =>
  APPLICATION_STATUS_OPTIONS.map((item) => ({
    value: item.value,
    label: item.label,
    type: applicationStatusType(item.value),
    count: studentStats.statusCounts[item.value] || 0
  }))
)

const dashboardStats = reactive({
  pendingTotal: 0,
  pendingTotalRaw: 0,
  submittedTotal: 0,
  approvedTotal: 0,
  applicationTotal: 0,
  publicizingTotal: 0,
  rejectedTotal: 0,
  quotaUsed: 0,
  quotaTotal: 0,
  usageRate: null,
  rateText: '未下达名额'
})

const objectionPending = ref('—')
const recentNotices = reactive([])

function go(path) {
  router.push(path)
}

onMounted(async () => {
  if (role.value === 0) {
    await loadStudentWorkspace()
  } else {
    await loadTeacherWorkspace()
  }
  await loadRecentNotices()
})

async function loadStudentWorkspace() {
  loading.studentProjects = true
  try {
    const projects = await listProjects({})
    studentStats.openProjectCount = (projects || []).filter((item) => item.applyOpen === true).length
  } catch (e) {
    // 单个卡片失败不影响其他卡片
  } finally {
    loading.studentProjects = false
  }

  loading.studentApplications = true
  try {
    const list = await myApplications({})
    const counts = {}
    ;(list || []).forEach((item) => {
      counts[item.status] = (counts[item.status] || 0) + 1
    })
    studentStats.applicationTotal = (list || []).length
    studentStats.statusCounts = counts
  } catch (e) {
    // 单个卡片失败不影响其他卡片
  } finally {
    loading.studentApplications = false
  }

  loading.poverty = true
  try {
    const cert = await myPovertyCert()
    if (cert && cert.level >= 1 && cert.level <= 3) {
      studentStats.certText = cert.levelText || ''
      studentStats.certYear = cert.academicYear || ''
    } else {
      studentStats.certText = ''
      studentStats.certYear = ''
    }
  } catch (e) {
    // 单个卡片失败不影响其他卡片
  } finally {
    loading.poverty = false
  }
}

async function loadTeacherWorkspace() {
  loading.dashboard = true
  let params = {}
  try {
    const projects = await listProjects({})
    if (projects && projects.length) {
      params = { projectId: projects[0].id }
    }
  } catch (e) {
    // 项目列表失败时退回跨项目汇总
  }
  try {
    const data = await getDashboard(params)
    const summary = (data && data.summary) || {}
    dashboardStats.submittedTotal = summary.submittedTotal || 0
    dashboardStats.pendingTotalRaw = summary.pendingTotal || 0
    dashboardStats.pendingTotal = dashboardStats.submittedTotal + dashboardStats.pendingTotalRaw
    dashboardStats.approvedTotal = summary.approvedTotal || 0
    dashboardStats.applicationTotal = summary.applicationTotal || 0
    dashboardStats.publicizingTotal = summary.publicizingTotal || 0
    dashboardStats.rejectedTotal = summary.rejectedTotal || 0
    dashboardStats.quotaUsed = summary.quotaUsed || 0
    dashboardStats.quotaTotal = summary.quotaTotal || 0
    dashboardStats.usageRate = summary.usageRate
    if (summary.usageRate === null || summary.usageRate === undefined) {
      dashboardStats.usageRate = 0
      dashboardStats.rateText = '未下达名额'
    } else {
      dashboardStats.rateText = `使用率 ${summary.usageRate}%`
    }
  } catch (e) {
    dashboardStats.rateText = '数据暂不可用'
  } finally {
    loading.dashboard = false
  }

  if (role.value === 2) {
    loading.objections = true
    try {
      const list = await listObjections({ status: 0 })
      objectionPending.value = Array.isArray(list) ? list.length : 0
    } catch (e) {
      objectionPending.value = '—'
    } finally {
      loading.objections = false
    }
  }
}

async function loadRecentNotices() {
  loading.notices = true
  try {
    const list = await listNotices({})
    recentNotices.splice(0, recentNotices.length, ...(list || []).slice(0, 3))
  } catch (e) {
    recentNotices.splice(0, recentNotices.length)
  } finally {
    loading.notices = false
  }
}
</script>

<style scoped>
.home {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.welcome-card,
.stat-card,
.quick-card,
.notice-card {
  border-radius: 10px;
}

.welcome-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.welcome {
  margin: 0;
  font-size: 22px;
  color: var(--app-text);
}

.tip {
  margin: 10px 0 0;
  font-size: 14px;
  color: var(--app-text-2);
}

.cards {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.cards:has(.stat-card:nth-child(4)) {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.stat-card {
  min-height: 140px;
}

.stat-label {
  font-size: 13px;
  color: var(--app-text-3);
}

.stat-value {
  margin: 10px 0 8px;
  font-size: 26px;
  font-weight: 600;
  color: var(--app-text);
}

.stat-year {
  margin-left: 6px;
  font-size: 12px;
  font-weight: 400;
  color: var(--app-text-3);
}

.stat-sub {
  font-size: 12px;
  color: var(--app-text-3);
  line-height: 1.6;
}

.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.stat-progress {
  margin-bottom: 6px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
}

.quick-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.notice-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border: 1px solid var(--app-border-light);
  border-radius: 8px;
  cursor: pointer;
}

.notice-item:hover {
  background: var(--app-bg);
}

.notice-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
  color: var(--app-text);
}

.notice-period {
  font-size: 12px;
  color: var(--app-text-3);
  white-space: nowrap;
}

.empty-text {
  padding: 16px 0;
  text-align: center;
  font-size: 13px;
  color: var(--app-text-3);
}

@media (max-width: 1100px) {
  .cards,
  .cards:has(.stat-card:nth-child(4)) {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .cards,
  .cards:has(.stat-card:nth-child(4)) {
    grid-template-columns: minmax(0, 1fr);
  }

  .welcome-row {
    flex-direction: column;
  }

  .notice-item {
    flex-wrap: wrap;
  }
}
</style>
