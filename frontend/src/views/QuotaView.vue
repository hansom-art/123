<template>
  <el-card shadow="never" class="page-card">
    <PageHeader title="名额下达" description="管理员按系手工填写名额，各系合计必须等于项目总名额；系内分班由线下决定" />
    <div class="toolbar">
      <span class="label">评审项目</span>
      <el-select v-model="projectId" placeholder="请选择项目" class="project-select" @change="handleProjectChange">
        <el-option v-for="item in projects" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <span v-if="currentProject" class="muted">
        总名额 {{ currentProject.totalQuota }} · 状态 {{ currentProject.statusText }}
      </span>
    </div>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="名额由管理员按系手工填写，系统不再按人数计算；各系合计必须等于项目总名额。系内如何分到班，由系里线下决定。"
      class="tip"
    />

    <template v-if="projectId">
      <div class="summary">
        <span>
          已分配
          <strong :class="isMatch ? 'ok' : 'danger'">{{ assignedTotal }}</strong>
          / {{ currentProject ? currentProject.totalQuota : 0 }}
        </span>
        <el-tag v-if="isMatch" type="success" effect="light">合计正确</el-tag>
        <el-tag v-else type="danger" effect="light">合计必须等于总名额</el-tag>
      </div>

      <el-table v-if="rows.length" :data="rows" size="small" class="rows-table">
        <el-table-column prop="departmentName" label="系" min-width="220" />
        <el-table-column prop="usedNum" label="已用名额" width="120" />
        <el-table-column label="本次下达名额" width="180">
          <template #default="{ row }">
            <el-input-number
              v-model="row.quotaNum"
              :min="0"
              :step="1"
              controls-position="right"
            />
          </template>
        </el-table-column>
        <el-table-column label="检查" min-width="180">
          <template #default="{ row }">
            <span v-if="row.usedNum > row.quotaNum" class="danger">
              低于已用 {{ row.usedNum }}，保存会失败
            </span>
            <span v-else class="muted">可保存</span>
          </template>
        </el-table-column>
      </el-table>
      <EmptyState
        v-else
        class="rows-empty"
        title="暂无系"
        description="请先在组织架构维护系与班级，再回来下达名额"
      />

      <div class="actions">
        <el-button
          type="primary"
          :loading="saving"
          :disabled="!canSave"
          @click="handleSave"
        >
          保存名额
        </el-button>
        <span class="muted">修改后直接保存，不再试算。</span>
      </div>
    </template>

    <div class="section-title">当前已下达</div>
    <SkeletonTable v-if="loadingQuota && quotas.length === 0" :rows="4" :columns="4" />
    <el-table v-else-if="quotas.length" :data="quotas" v-loading="loadingQuota">
      <el-table-column prop="departmentName" label="系" min-width="180" />
      <el-table-column prop="quotaNum" label="下达名额" width="120" />
      <el-table-column prop="usedNum" label="已用名额" width="120" />
      <el-table-column label="下达时间" min-width="160">
        <template #default="{ row }"><span class="num">{{ formatDateTime(row.createdAt) }}</span></template>
      </el-table-column>
    </el-table>
    <EmptyState
      v-else
      title="还没有下达名额"
      description="选择项目后按系填写名额并保存，保存结果会显示在这里"
    />
  </el-card>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { listProjects } from '@/api/project'
import { listDepartments } from '@/api/org'
import { batchQuota, listQuotas } from '@/api/quota'
import { formatDateTime } from '@/utils/format'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'

const projects = ref([])
const departments = ref([])
const projectId = ref(null)
const quotas = ref([])
const rows = ref([])
const loadingQuota = ref(false)
const saving = ref(false)

const currentProject = computed(() => projects.value.find((item) => item.id === projectId.value) || null)
const assignedTotal = computed(() => rows.value.reduce((sum, row) => sum + (row.quotaNum || 0), 0))
const isMatch = computed(() => !!currentProject.value && assignedTotal.value === currentProject.value.totalQuota)
const canSave = computed(() => !!projectId.value && isMatch.value && !saving.value)

onMounted(async () => {
  try {
    const [projectList, deptList] = await Promise.all([listProjects({}), listDepartments()])
    projects.value = projectList
    departments.value = deptList
  } catch (e) {
    ElMessage.error(e.message)
  }
})

async function handleProjectChange() {
  quotas.value = []
  rows.value = []
  if (!projectId.value) return
  await loadQuotas()
  buildRows()
}

async function loadQuotas() {
  loadingQuota.value = true
  try {
    quotas.value = await listQuotas(projectId.value)
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loadingQuota.value = false
  }
}

function buildRows() {
  rows.value = departments.value.map((dept) => {
    const exists = quotas.value.find((item) => item.departmentId === dept.id)
    return {
      departmentId: dept.id,
      departmentName: dept.name,
      usedNum: exists ? exists.usedNum || 0 : 0,
      quotaNum: exists ? exists.quotaNum || 0 : 0
    }
  })
}

async function handleSave() {
  if (!projectId.value) return
  if (!isMatch.value) {
    ElMessage.warning(`各系名额合计必须等于项目总名额 ${currentProject.value.totalQuota}`)
    return
  }
  saving.value = true
  try {
    quotas.value = await batchQuota({
      projectId: projectId.value,
      items: rows.value.map((row) => ({
        departmentId: row.departmentId,
        quotaNum: row.quotaNum || 0
      }))
    })
    buildRows()
    ElMessage.success('名额已保存')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.page-card {
  border-radius: 10px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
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
  max-width: 100%;
}

.muted {
  font-size: 13px;
  color: var(--app-text-3);
}

.tip {
  margin-bottom: 16px;
}

.summary {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  font-size: 14px;
}

.ok {
  color: var(--app-success);
}

.danger {
  color: var(--app-danger);
}

.rows-table {
  margin-bottom: 12px;
}

.rows-empty {
  margin-bottom: 12px;
  border: 1px dashed var(--app-border);
  border-radius: var(--app-radius-s);
}

.actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  margin: 16px 0 10px;
}
</style>
