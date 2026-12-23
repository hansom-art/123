<template>
  <div class="stats">
    <el-card shadow="never" class="page-card">
      <PageHeader title="统计看板" description="管理员全院按系/按班汇总；辅导员只看本系；学生数只统计正常学生" />

      <FilterBar>
        <span class="label">评审项目</span>
        <el-select v-model="projectId" class="project-select" @change="load">
          <el-option :value="0" label="全部项目（跨项目汇总）" />
          <el-option v-for="item in projects" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-button :loading="loading" @click="load">刷新</el-button>
        <span class="muted">学生数按 user 表正常学生实时统计；名额与已用来自 quota</span>
      </FilterBar>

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
        <StatCard
          label="申请总数"
          :value="summary.applicationTotal || 0"
          :hint="`已通过 ${summary.approvedTotal || 0} · 公示中 ${summary.publicizingTotal || 0}`"
          tone="primary"
        />
        <StatCard
          label="待处理申请"
          :value="pendingTotal"
          :hint="`已提交 ${summary.submittedTotal || 0} · 待审核 ${summary.pendingTotal || 0}`"
          tone="warning"
        />
        <StatCard
          label="已通过"
          :value="summary.approvedTotal || 0"
          :hint="`驳回 ${summary.rejectedTotal || 0} · 学生 ${summary.studentTotal || 0} 人`"
          tone="success"
        />
        <StatCard
          label="名额使用"
          :value="`${summary.quotaUsed || 0} / ${summary.quotaTotal || 0}`"
          :hint="rateText(summary.usageRate)"
          :progress="summary.usageRate || 0"
          tone="primary"
        />
      </div>

      <div class="chart-grid">
        <div class="chart-card">
          <div class="chart-head">
            <span class="chart-title">按系名额使用率</span>
            <span v-if="dashboard" class="chart-sub">{{ dashboard.projectName }} · {{ dashboard.projectStatusText }}</span>
          </div>
          <HBarList :items="quotaChartItems" suffix="%" empty-text="未下达" />
        </div>

        <div class="chart-card">
          <div class="chart-title">认定等级分布</div>
          <DonutChart :items="certChartItems" total-label="认定总数" />
        </div>
      </div>

      <div class="chart-card chart-full">
        <div class="chart-title">申请状态分布</div>
        <StatusBars :items="statusChartItems" />
      </div>

      <el-collapse class="detail-collapse">
        <el-collapse-item title="查看明细数据" name="detail">
          <div class="section-title">
            按系汇总
            <span v-if="dashboard" class="section-sub">{{ dashboard.projectName }} · {{ dashboard.projectStatusText }}</span>
          </div>
          <el-table :data="dashboard ? dashboard.departments : []" empty-text="暂无系数据">
            <el-table-column prop="departmentName" label="系" min-width="140" show-overflow-tooltip />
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
                  <span class="rate-text num">{{ row.usageRate }}%</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="applicationCount" label="申请数" width="100" />
            <el-table-column prop="approvedCount" label="已通过" width="100" />
          </el-table>

          <div class="section-title">按班汇总</div>
          <el-table :data="dashboard ? dashboard.classes : []" empty-text="暂无班级数据">
            <el-table-column prop="className" label="班级" min-width="140" show-overflow-tooltip />
            <el-table-column prop="departmentName" label="系" min-width="120" show-overflow-tooltip />
            <el-table-column prop="studentCount" label="学生数" width="90" />
            <el-table-column prop="applicationCount" label="申请数" width="90" />
            <el-table-column prop="approvedCount" label="已通过" width="90" />
            <el-table-column label="认定 A" width="90">
              <template #default="{ row }">
                <el-tag v-if="row.certA" type="primary" effect="light">{{ row.certA }}</el-tag>
                <span v-else class="muted">0</span>
              </template>
            </el-table-column>
            <el-table-column label="认定 B" width="90">
              <template #default="{ row }">
                <el-tag v-if="row.certB" type="primary" effect="plain">{{ row.certB }}</el-tag>
                <span v-else class="muted">0</span>
              </template>
            </el-table-column>
            <el-table-column label="认定 C" width="90">
              <template #default="{ row }">
                <el-tag v-if="row.certC" type="info" effect="light">{{ row.certC }}</el-tag>
                <span v-else class="muted">0</span>
              </template>
            </el-table-column>
          </el-table>

          <div class="section-title">申请状态分布</div>
          <el-table :data="dashboard ? dashboard.statusCounts : []" size="small" class="status-table">
            <el-table-column prop="statusText" label="状态" width="140" />
            <el-table-column prop="count" label="数量" width="100" />
            <el-table-column label="占比">
              <template #default="{ row }">{{ percent(row.count) }}</template>
            </el-table-column>
          </el-table>
        </el-collapse-item>
      </el-collapse>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useUserStore } from '@/store/user'
import { listProjects } from '@/api/project'
import { getDashboard } from '@/api/stats'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import StatCard from '@/components/StatCard.vue'
import HBarList from '@/components/charts/HBarList.vue'
import DonutChart from '@/components/charts/DonutChart.vue'
import StatusBars from '@/components/charts/StatusBars.vue'

const { role } = storeToRefs(useUserStore())

const projects = ref([])
const projectId = ref(0)
const dashboard = ref(null)
const loading = ref(false)

const summary = computed(() => (dashboard.value && dashboard.value.summary) || {})
const pendingTotal = computed(
  () => (summary.value.submittedTotal || 0) + (summary.value.pendingTotal || 0)
)

const quotaChartItems = computed(() => {
  const rows = dashboard.value ? dashboard.value.departments : []
  return rows.map((row) => {
    const notSet = row.usageRate === null || row.usageRate === undefined
    return {
      label: row.departmentName,
      value: notSet ? null : Number(row.usageRate),
      max: 100,
      caption: notSet
        ? `名额 ${row.quotaNum || 0} / 已用 ${row.usedNum || 0} · 未下达`
        : `名额 ${row.quotaNum || 0} / 已用 ${row.usedNum || 0}`
    }
  })
})

const certChartItems = computed(() => {
  const rows = dashboard.value ? dashboard.value.classes : []
  let a = 0
  let b = 0
  let c = 0
  rows.forEach((row) => {
    a += Number(row.certA) || 0
    b += Number(row.certB) || 0
    c += Number(row.certC) || 0
  })
  return [
    { label: 'A 档', value: a, color: 'var(--chart-a)' },
    { label: 'B 档', value: b, color: 'var(--chart-b)' },
    { label: 'C 档', value: c, color: 'var(--chart-c)' }
  ]
})

const statusChartItems = computed(() => {
  const rows = dashboard.value ? dashboard.value.statusCounts : []
  return rows.map((row) => ({ label: row.statusText, count: Number(row.count) || 0 }))
})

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
.stats {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-card {
  border-radius: var(--app-radius-m);
}

.label {
  font-size: 14px;
  color: var(--app-text-2);
}

.project-select {
  width: 300px;
  max-width: 100%;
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
  gap: 14px;
}

.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  align-items: start;
  gap: 14px;
  margin-top: 16px;
}

.chart-card {
  padding: 16px 18px;
  background: var(--app-surface);
  border: 1px solid var(--app-border-light);
  border-radius: var(--app-radius-m);
  box-shadow: var(--app-shadow-1);
  min-width: 0;
}

.chart-full {
  margin-top: 14px;
}

.chart-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 4px;
}

.chart-title {
  margin-bottom: 14px;
  font-size: 14px;
  font-weight: 600;
  color: var(--app-text);
}

.chart-head .chart-title {
  margin-bottom: 0;
}

.chart-sub {
  font-size: 12px;
  color: var(--app-text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.detail-collapse {
  margin-top: 16px;
  border-top: none;
  border-bottom: none;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--app-text);
  margin: 20px 0 10px;
}

.section-title:first-child {
  margin-top: 4px;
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

@media (max-width: 1280px) {
  .chart-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 640px) {
  .cards {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
