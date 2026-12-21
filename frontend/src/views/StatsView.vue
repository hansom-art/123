<template>
  <div class="stats">
    <el-card shadow="never" class="page-card">
      <div class="toolbar">
        <span class="label">评审项目</span>
        <el-select v-model="projectId" class="project-select" @change="load">
          <el-option :value="0" label="全部项目（跨项目汇总）" />
          <el-option v-for="item in projects" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-button :loading="loading" @click="load">刷新</el-button>
        <span class="muted">
          口径：学生数按 user 表实时统计；名额与已用来自 quota，下达时手填人数单列
        </span>
      </div>

      <el-alert
        v-if="role === 2"
        type="info"
        :closable="false"
        show-icon
        title="辅导员视角：只统计本系数据"
        class="tip"
      />
      <el-alert
        v-else
        type="info"
        :closable="false"
        show-icon
        title="管理员视角：全院按系、按班汇总；未在组织架构里登记的班级不计入统计"
        class="tip"
      />

      <div v-loading="loading" class="cards">
        <div class="stat-card">
          <div class="stat-label">申请总数</div>
          <div class="stat-value">{{ summary.applicationTotal || 0 }}</div>
          <div class="stat-sub">
            已通过 {{ summary.approvedTotal || 0 }} · 公示中 {{ summary.publicizingTotal || 0 }}
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-label">待处理申请</div>
          <div class="stat-value">{{ pendingTotal }}</div>
          <div class="stat-sub">
            已提交 {{ summary.submittedTotal || 0 }} · 待审核 {{ summary.pendingTotal || 0 }}
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-label">已通过</div>
          <div class="stat-value">{{ summary.approvedTotal || 0 }}</div>
          <div class="stat-sub">驳回 {{ summary.rejectedTotal || 0 }} · 学生 {{ summary.studentTotal || 0 }} 人</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">名额使用</div>
          <div class="stat-value">{{ summary.quotaUsed || 0 }} / {{ summary.quotaTotal || 0 }}</div>
          <el-progress
            :percentage="summary.usageRate || 0"
            :stroke-width="8"
            :show-text="false"
            class="stat-progress"
          />
          <div class="stat-sub">{{ rateText(summary.usageRate) }}</div>
        </div>
      </div>

      <div class="section-title">
        按系汇总
        <span v-if="dashboard" class="section-sub">{{ dashboard.projectName }} · {{ dashboard.projectStatusText }}</span>
      </div>
      <el-table :data="dashboard ? dashboard.departments : []" empty-text="暂无系数据">
        <el-table-column prop="departmentName" label="系" min-width="140" />
        <el-table-column prop="studentCount" label="实际学生数" width="110" />
        <el-table-column label="下达时填写" width="110">
          <template #default="{ row }">{{ row.declaredStudentCount === null ? '—' : row.declaredStudentCount }}</template>
        </el-table-column>
        <el-table-column prop="quotaNum" label="下达名额" width="100" />
        <el-table-column prop="usedNum" label="已用名额" width="100" />
        <el-table-column label="使用率" min-width="180">
          <template #default="{ row }">
            <div v-if="row.usageRate === null" class="muted">—</div>
            <div v-else class="rate-cell">
              <el-progress :percentage="row.usageRate" :stroke-width="8" :show-text="false" class="rate-bar" />
              <span class="rate-text">{{ row.usageRate }}%</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="applicationCount" label="申请数" width="100" />
        <el-table-column prop="approvedCount" label="已通过" width="100" />
      </el-table>

      <div class="section-title">按班汇总</div>
      <el-table :data="dashboard ? dashboard.classes : []" empty-text="暂无班级数据">
        <el-table-column prop="className" label="班级" min-width="140" />
        <el-table-column prop="departmentName" label="系" min-width="120" />
        <el-table-column prop="studentCount" label="学生数" width="90" />
        <el-table-column prop="applicationCount" label="申请数" width="90" />
        <el-table-column prop="approvedCount" label="已通过" width="90" />
        <el-table-column label="认定 A" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.certA" type="danger" effect="light">{{ row.certA }}</el-tag>
            <span v-else class="muted">0</span>
          </template>
        </el-table-column>
        <el-table-column label="认定 B" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.certB" type="warning" effect="light">{{ row.certB }}</el-tag>
            <span v-else class="muted">0</span>
          </template>
        </el-table-column>
        <el-table-column label="认定 C" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.certC" type="success" effect="light">{{ row.certC }}</el-tag>
            <span v-else class="muted">0</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="section-title">申请状态分布</div>
      <el-table :data="dashboard ? dashboard.statusCounts : []" border size="small" class="status-table">
        <el-table-column prop="statusText" label="状态" width="140" />
        <el-table-column prop="count" label="数量" width="100" />
        <el-table-column label="占比">
          <template #default="{ row }">{{ percent(row.count) }}</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useUserStore } from '@/store/user'
import { listProjects } from '@/api/project'
import { getDashboard } from '@/api/stats'

const { role } = storeToRefs(useUserStore())

const projects = ref([])
const projectId = ref(0)
const dashboard = ref(null)
const loading = ref(false)

const summary = computed(() => (dashboard.value && dashboard.value.summary) || {})
const pendingTotal = computed(
  () => (summary.value.submittedTotal || 0) + (summary.value.pendingTotal || 0)
)

onMounted(async () => {
  try {
    projects.value = await listProjects({})
    projectId.value = projects.value.length ? projects.value[0].id : 0
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  }
})

async function load() {
  loading.value = true
  try {
    const params = projectId.value ? { projectId: projectId.value } : {}
    dashboard.value = await getDashboard(params)
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function rateText(value) {
  return value === null || value === undefined ? '未下达名额' : `${value}%`
}

function percent(count) {
  const total = summary.value.applicationTotal || 0
  if (!total) return '—'
  return `${Math.round((count * 100) / total)}%`
}
</script>

<style scoped>
.page-card {
  border-radius: 10px;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.label {
  font-size: 14px;
  color: var(--app-text-2);
}

.project-select {
  width: 320px;
}

.muted {
  font-size: 13px;
  color: var(--app-text-3);
}

.tip {
  margin-bottom: 16px;
}

.cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 8px;
}

.stat-card {
  border: 1px solid var(--app-border-light);
  border-radius: 8px;
  padding: 14px 16px;
  background: #fff;
}

.stat-label {
  font-size: 13px;
  color: var(--app-text-3);
}

.stat-value {
  margin: 8px 0 6px;
  font-size: 26px;
  font-weight: 600;
  color: var(--app-text);
}

.stat-sub {
  font-size: 12px;
  color: var(--app-text-3);
}

.stat-progress {
  margin-bottom: 6px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--app-text);
  margin: 20px 0 10px;
}

.section-sub {
  margin-left: 10px;
  font-weight: 400;
  font-size: 12px;
  color: var(--app-text-3);
}

.rate-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rate-bar {
  flex: 1;
}

.rate-text {
  width: 40px;
  font-size: 12px;
  color: var(--app-text-2);
}

.status-table {
  max-width: 520px;
}

@media (max-width: 1100px) {
  .cards {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
